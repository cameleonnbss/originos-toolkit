package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Appearance
import dev.cameleonnbss.originostoolkit.core.Backup
import dev.cameleonnbss.originostoolkit.core.BackupCodec
import dev.cameleonnbss.originostoolkit.core.BackupManager
import dev.cameleonnbss.originostoolkit.core.BackupPreferences
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.LauncherIcon
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.SharedPrefsJournalStore
import dev.cameleonnbss.originostoolkit.core.SharedPrefsSnapshotStore
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * What a new launch reads back from disk, and what a restore asks the UI to do.
 *
 * A phone restart cannot be produced in a JVM test. A new ViewModel and a new
 * `Prefs` over the same Android application are the honest equivalent: the bug
 * this covers was a store that existed on disk but was not loaded into the
 * first state after launch.
 */
@RunWith(RobolectricTestRunner::class)
class RestartPersistenceTest {

    private val application: Context get() = RuntimeEnvironment.getApplication()

    @Before
    @After
    fun clearStores() {
        listOf("settings", "journal", "config_snapshots", "modifications").forEach { name ->
            application.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private class IdleRunner : ShellRunner {
        override val label = "restart fake"
        override val level = AccessLevel.NONE
        override val canWrite = false
        override fun isAvailable() = true
        override fun exec(call: ShellCall) = ShellResult(call.render())
    }

    private class FakeProvider(private val runner: ShellRunner) : RunnerProvider {
        override val active: ShellRunner get() = runner
        override val state = ShizukuState()
    }

    private class MemoryJournal : JournalStore {
        private val rows = mutableListOf<JournalEntry>()
        override fun load() = rows.toList()
        override fun save(entries: List<JournalEntry>) {
            rows.clear()
            rows += entries
        }
    }

    private fun container(): AppContainer = AppContainer(
        application,
        engineOverride = TweakEngine(FakeProvider(IdleRunner()), MemoryJournal()),
    )

    private fun waitFor(what: String, timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("timed out waiting for $what")
    }

    private fun waitForInitialRead(viewModel: ToolkitViewModel) {
        Thread.sleep(150)
        waitFor("the initial read") { !viewModel.state.value.busy }
    }

    @Test
    fun theSavedSafetySnapshotsAreOnScreenAtLaunch() {
        SharedPrefsSnapshotStore(application).record(
            label = "Avant le test",
            journal = listOf(
                JournalEntry(
                    tweakId = "show-touches",
                    name = "Afficher les appuis",
                    appliedAt = "2026-12-15T10:00:00",
                    inverse = emptyList(),
                ),
            ),
        )

        // A fresh ViewModel is what the next launch gets.
        val store = ViewModelStore()
        val viewModel = ViewModelProvider(store, ToolkitViewModel.Factory(container()))[
            ToolkitViewModel::class.java,
        ]
        waitForInitialRead(viewModel)

        assertEquals(1, viewModel.state.value.snapshots.size)
        assertEquals("Avant le test", viewModel.state.value.snapshots.first().label)
        store.clear()
    }

    @Test
    fun restoringLookLanguageAndIconUpdatesPrefsAndAsksForOneRecreate() {
        val prefs = Prefs(application)
        prefs.themeStyle = ThemeStyle.ORIGIN.id
        prefs.themeMode = "light"
        prefs.languageTag = "en"
        prefs.iconStyle = LauncherIcon.GAUGE.id
        val raw = BackupCodec.encode(
            Backup(
                appVersion = "1.30.0",
                exportedAt = "2026-12-15T10:00:00",
                preferences = BackupPreferences(
                    languageTag = "fr",
                    themeStyle = ThemeStyle.GLASS.id,
                    themeMode = "dark",
                    iconStyle = LauncherIcon.PRISM.id,
                ),
            ),
        )

        val store = ViewModelStore()
        val viewModel = ViewModelProvider(store, ToolkitViewModel.Factory(container()))[
            ToolkitViewModel::class.java,
        ]
        waitForInitialRead(viewModel)
        viewModel.importConfig(raw)
        waitFor("the restore") {
            !viewModel.state.value.busy && viewModel.state.value.importReport != null
        }

        assertTrue(viewModel.state.value.restoreRestartPending)
        val next = Prefs(application)
        assertEquals(ThemeStyle.GLASS.id, next.themeStyle)
        assertEquals("dark", next.themeMode)
        assertEquals("fr", next.languageTag)
        assertEquals(LauncherIcon.PRISM.id, next.iconStyle)
        assertEquals(ThemeStyle.GLASS, Appearance.read(next, nowMinutes = 12 * 60).style)

        viewModel.consumeRestoreRestart()
        assertFalse(viewModel.state.value.restoreRestartPending)
        store.clear()
    }

    @Test
    fun restoringOnlyANonVisualSettingDoesNotAskForARecreate() {
        val prefs = Prefs(application)
        prefBlock()
        val raw = BackupCodec.encode(
            Backup(
                appVersion = "1.30.0",
                exportedAt = "2026-12-15T10:00:00",
                preferences = BackupPreferences(experimentalEnabled = true),
            ),
        )
        val report = BackupManager(prefs, SharedPrefsJournalStore(application)).restore(raw)
        assertTrue(report.ok)
        assertTrue(Prefs(application).experimentalEnabled)
        assertFalse(report.restartRequired)
    }

    private fun prefBlock() {
        val prefs = Prefs(application)
        prefs.themeStyle = ThemeStyle.ORIGIN.id
        prefs.themeMode = "light"
        prefs.languageTag = "en"
        prefs.iconStyle = LauncherIcon.GAUGE.id
    }
}
