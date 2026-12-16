package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The row's button is wired to the row, not to whatever tweak is first. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class JournalScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val row = Modification(
        id = "row-1",
        tweakId = "show-touches",
        tweakName = "Afficher les appuis",
        kind = ModificationKind.APPLY,
        at = "2026-12-13T20:41:03",
        oldValue = "0",
        newValue = "1",
        undoActions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "0")),
        ),
        redoActions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "1")),
        ),
    )

    @Test
    fun theRowButtonUndoesThatRow() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val state = ToolkitUiState(
            catalog = Catalog(1, "", emptyList(), emptyList(), emptyList(), emptyList()),
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
            history = listOf(row),
        )
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                JournalScreen(state = state, viewModel = viewModel, onOpenTweaks = {})
            }
        }

        compose.onNodeWithTag("journal.undo.${row.id}").performClick()
        verify(viewModel).undoModification(row)
    }

    @Test
    fun theListOffersAReadableTextExport() {
        val state = ToolkitUiState(
            catalog = Catalog(1, "", emptyList(), emptyList(), emptyList(), emptyList()),
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
            history = listOf(row),
        )
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                JournalScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenTweaks = {},
                )
            }
        }
        compose.onNodeWithTag("journal.export").assertIsEnabled()
    }
}
