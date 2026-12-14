package dev.cameleonnbss.originostoolkit

import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.FavoriteTileAction
import dev.cameleonnbss.originostoolkit.core.FavoriteTileModel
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
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetToggle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FavoriteTileTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val catalog: Catalog = AppContainer(context).catalog

    private class Shell : ShellRunner {
        var value = "0"
        override val label = "tile fake"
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
    fun theFirstCatalogFavoriteIsTheTileAndAnEmptyListOpensTheApp() {
        val empty = FavoriteTileModel.from(emptySet(), catalog.tweaks, emptySet()) { true }
        assertFalse(empty.hasFavorite)
        assertEquals(FavoriteTileAction.OPEN_APP, empty.action)

        val model = FavoriteTileModel.from(
            setOf("show-touches"),
            catalog.tweaks,
            setOf("show-touches"),
        ) { true }
        assertEquals("show-touches", model.tweakId)
        assertTrue(model.active)
        assertEquals(FavoriteTileAction.REVERT, model.action)
        assertEquals(catalog.tweak("show-touches")?.name, model.title)
    }

    @Test
    fun tappingTheTileUsesTheRealEngineAndTheStateFollowsTheDevice() {
        val shell = Shell()
        val engine = TweakEngine(Provider(shell), Journal())
        val tweak = requireNotNull(catalog.tweak("show-touches"))
        fun model() = FavoriteTileModel.from(
            favorites = setOf(tweak.id),
            tweaks = catalog.tweaks,
            applied = engine.journal.map { it.tweakId }.toSet(),
            canRun = engine::canRun,
        )

        assertFalse(model().active)
        assertEquals(FavoriteTileAction.APPLY, model().action)
        assertTrue(FavoritesWidgetToggle.run(engine, tweak))
        assertEquals("1", shell.value)
        assertTrue(model().active)
        assertEquals(FavoriteTileAction.REVERT, model().action)
        assertTrue(FavoritesWidgetToggle.run(engine, tweak))
        assertEquals("0", shell.value)
        assertFalse(model().active)
    }
}
