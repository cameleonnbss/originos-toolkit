package dev.cameleonnbss.originostoolkit

import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetAction
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetModel
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetToggle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FavoritesWidgetTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val catalog: Catalog = AppContainer(context).catalog

    private class Shell : ShellRunner {
        var value = "0"
        override val label = "widget fake"
        override val level = AccessLevel.SHELL
        override val canWrite = true
        override fun isAvailable() = true
        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            return when {
                command == "settings get system show_touches" ->
                    ShellResult(command, stdout = "$value\n")
                command.startsWith("settings put system show_touches ") -> {
                    value = command.substringAfterLast(' ')
                    ShellResult(command)
                }
                else -> ShellResult(command)
            }
        }
    }

    private class Provider(private val shell: Shell) : RunnerProvider {
        override val active: ShellRunner get() = shell
        override val state = ShizukuState(binderAlive = true, permissionGranted = true)
    }

    private class Journal : JournalStore {
        private val rows = mutableListOf<JournalEntry>()
        override fun load() = rows.toList()
        override fun save(entries: List<JournalEntry>) {
            rows.clear()
            rows += entries
        }
    }

    @Test
    fun threeFavoritesAreExposedWithTheirStateAndAction() {
        val ids = listOf("show-touches", "show-battery-percentage", "clock-24-hour")
        val model = FavoritesWidgetModel.from(
            favorites = ids.toSet(),
            tweaks = catalog.tweaks,
            applied = setOf("show-touches"),
            canRun = { true },
        )
        assertEquals(3, model.rows.size)
        assertEquals(ids.toSet(), model.rows.map { it.tweakId }.toSet())
        val touch = model.rows.first { it.tweakId == "show-touches" }
        val battery = model.rows.first { it.tweakId == "show-battery-percentage" }
        assertEquals(FavoriteWidgetAction.REVERT, touch.action)
        assertTrue(touch.state)
        assertEquals(FavoriteWidgetAction.APPLY, battery.action)
        assertFalse(battery.state)
        assertTrue(model.rows.all { it.title.isNotBlank() })
    }

    @Test
    fun tappingAnUnappliedRowReachesTheEngineAndTogglesTheValue() {
        val shell = Shell()
        val engine = TweakEngine(Provider(shell), Journal())
        val tweak = requireNotNull(catalog.tweak("show-touches"))
        assertEquals("0", shell.value)
        assertTrue(FavoritesWidgetToggle.run(engine, tweak))
        assertEquals("1", shell.value)
        assertTrue(engine.isApplied(tweak.id))
        assertTrue(FavoritesWidgetToggle.run(engine, tweak))
        assertEquals("0", shell.value)
        assertFalse(engine.isApplied(tweak.id))
    }
}
