package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The one thing a JVM test can honestly prove about "the apply keeps going":
 * the `ToolkitViewModel` lives in the Activity's `ViewModelStore`, so the same
 * instance and the same `busy` StateFlow are handed to the recreated Activity
 * while the engine is still inside a shell write.
 *
 * A real rotation is done by the Activity lifecycle; a physical device is still
 * the only way to see the Shizuku helper stay alive across it. This test locks
 * the app-side half: no second ViewModel, no lost in-flight flag.
 */
@RunWith(RobolectricTestRunner::class)
class InFlightApplyTest {

    private val application: Context get() = RuntimeEnvironment.getApplication()

    private val tweak = Tweak(
        id = "inflight",
        name = "Réglage en cours",
        category = "display",
        summary = "",
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = false,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action(
                "settings_put",
                mapOf("ns" to "system", "key" to "show_touches", "value" to "1"),
            ),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    /** Blocks the write itself, after the probe and the journal record. */
    private class BlockingRunner : ShellRunner {
        override val label: String = "test shell"
        override val level: AccessLevel = AccessLevel.SHELL
        override val canWrite: Boolean = true
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        @Volatile private var written = false

        override fun isAvailable(): Boolean = true

        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            if (command.contains("settings put") && command.contains("show_touches")) {
                entered.countDown()
                release.await(5, TimeUnit.SECONDS)
                written = true
                return ShellResult(command, stdout = "")
            }
            if (command.contains("settings get") && command.contains("show_touches")) {
                return ShellResult(command, stdout = if (written) "1" else "0")
            }
            return ShellResult(command, stdout = "")
        }
    }

    private class FakeProvider(private val runner: ShellRunner) : RunnerProvider {
        override val active: ShellRunner get() = runner
        override val state: ShizukuState =
            ShizukuState(binderAlive = true, permissionGranted = true)
    }

    private class MemoryJournal : JournalStore {
        private val entries = mutableListOf<JournalEntry>()
        override fun load(): List<JournalEntry> = entries.toList()
        override fun save(entries: List<JournalEntry>) {
            this.entries.clear()
            this.entries += entries
        }
    }

    private fun waitFor(what: String, timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("timed out waiting for $what")
    }

    @Test
    fun anInFlightApplyKeepsTheSameViewModelAndTheBusyState() {
        val runner = BlockingRunner()
        val engine = TweakEngine(FakeProvider(runner), MemoryJournal())
        val container = AppContainer(application, engineOverride = engine)
        val store = ViewModelStore()
        fun viewModel() = ViewModelProvider(store, ToolkitViewModel.Factory(container))[
            ToolkitViewModel::class.java,
        ]

        Prefs(application).favoriteTweaks = emptySet()
        val first = viewModel()
        // Let the initial read finish before taking the single work permit.
        Thread.sleep(150)
        waitFor("the initial read") { !first.state.value.busy }

        first.applyTweak(tweak)
        assertTrue("the engine never reached the write", runner.entered.await(5, TimeUnit.SECONDS))
        assertTrue("the ViewModel should report busy during the write", first.state.value.busy)

        // This is what the recreated Activity asks the ViewModelStore for.
        val second = viewModel()
        assertSame("recreation must reuse the same ToolkitViewModel", first, second)
        assertTrue("the busy flag must survive recreation", second.state.value.busy)

        runner.release.countDown()
        waitFor("the apply to finish") { !second.state.value.busy }
        assertTrue("the write completed", engine.isApplied(tweak.id))
        // Let the ViewModel stop its collectors before Robolectric resets the
        // Android environment; a live IO coroutine would race that reset.
        store.clear()
    }

    @Test
    fun favoritesSurviveANewViewModel() {
        val runner = BlockingRunner()
        runner.release.countDown()
        val container = AppContainer(
            application,
            engineOverride = TweakEngine(FakeProvider(runner), MemoryJournal()),
        )
        Prefs(application).favoriteTweaks = emptySet()

        val firstStore = ViewModelStore()
        val first = ViewModelProvider(firstStore, ToolkitViewModel.Factory(container))[
            ToolkitViewModel::class.java,
        ]
        waitFor("the first initial read") { !first.state.value.busy }
        first.toggleFavorite(tweak.id)
        assertTrue(first.state.value.favorites.contains(tweak.id))
        firstStore.clear()

        // The Activity is gone and its ViewModel was cleared; only the saved
        // favourite can bring the star back.
        val secondStore = ViewModelStore()
        val second = ViewModelProvider(secondStore, ToolkitViewModel.Factory(container))[
            ToolkitViewModel::class.java,
        ]
        waitFor("the second initial read") { !second.state.value.busy }
        assertTrue(
            "favourites must survive ViewModel recreation",
            second.state.value.favorites.contains(tweak.id),
        )
        secondStore.clear()
        Prefs(application).favoriteTweaks = emptySet()
    }
}
