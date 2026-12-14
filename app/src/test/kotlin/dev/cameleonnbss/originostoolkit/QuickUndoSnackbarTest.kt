package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationStore
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import dev.cameleonnbss.originostoolkit.ui.components.MessageSnackbarEffect
import dev.cameleonnbss.originostoolkit.ui.components.QuickUndoBar
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The bottom bar is not a label: its Annuler button runs the row's inverse and
 * the device value really goes back. The test applies with the real engine,
 * mounts the real snackbar host, clicks Annuler and reads the fake setting.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h900dp-xhdpi")
class QuickUndoSnackbarTest {

    @get:Rule
    val compose = createComposeRule()

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = JSONObject(File(dir, "awesome.json").readText()),
        )
    }

    private class StatefulShell : ShellRunner {
        var value = "0"
        override val label = "quick undo fake"
        override val level = AccessLevel.SHELL
        override val canWrite = true
        override fun isAvailable() = true

        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            return when {
                command == "settings get system show_touches" -> ShellResult(command, stdout = "$value\n")
                command.startsWith("settings put system show_touches ") -> {
                    value = command.substringAfterLast(' ')
                    ShellResult(command)
                }
                command == "settings delete system show_touches" -> {
                    value = ""
                    ShellResult(command)
                }
                else -> ShellResult(command)
            }
        }
    }

    private class Provider(private val runner: ShellRunner) : RunnerProvider {
        override val active: ShellRunner get() = runner
        override val state = ShizukuState(binderAlive = true, permissionGranted = true)
    }

    private class MemoryJournal : JournalStore {
        private val rows = mutableListOf<dev.cameleonnbss.originostoolkit.core.JournalEntry>()
        override fun load() = rows.toList()
        override fun save(entries: List<dev.cameleonnbss.originostoolkit.core.JournalEntry>) {
            rows.clear()
            rows += entries
        }
    }

    private class MemoryHistory : ModificationStore {
        private val rows = mutableListOf<Modification>()
        override fun load() = rows.toList()
        override fun append(entry: Modification) {
            rows += entry
        }
    }

    @Test
    fun clickingAnnulerInTheBarRestoresTheOldValue() {
        val shell = StatefulShell()
        val engine = TweakEngine(Provider(shell), MemoryJournal(), MemoryHistory())
        val tweak = requireNotNull(catalog.tweak("show-touches"))

        assertTrue(engine.apply(tweak).ok)
        assertEquals("1", shell.value)
        val row = engine.modifications().single()

        var undone = false
        val message = "« ${tweak.name} » appliqué."
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                val host = remember { SnackbarHostState() }
                Scaffold(
                    snackbarHost = {
                        SnackbarHost(host) { data ->
                            QuickUndoBar(
                                message = data.visuals.message,
                                actionLabel = data.visuals.actionLabel,
                                onAction = { data.performAction() },
                            )
                        }
                    },
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        MessageSnackbarEffect(
                            message = message,
                            hostState = host,
                            onShown = {},
                            actionLabel = "Annuler",
                            onAction = {
                                undone = engine.undoModification(row, tweak).ok
                            },
                        )
                    }
                }
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(message, substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithText("Annuler").performClick()
        compose.waitUntil(5_000) { undone }

        assertTrue("the snackbar action failed", undone)
        assertEquals("0", shell.value)
    }
}
