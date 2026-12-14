package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The visible controls must filter the visible rows, not just hold a value. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class JournalFilterUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun row(id: String, name: String, kind: ModificationKind) = Modification(
        id = id,
        tweakId = id,
        tweakName = name,
        kind = kind,
        at = "2026-12-14T10:00:00",
        oldValue = "0",
        newValue = "1",
    )

    private val rows = listOf(
        row("a", "Réglages système", ModificationKind.APPLY),
        row("b", "NFC", ModificationKind.REVERT),
        row("c", "Veille", ModificationKind.UNDO),
    )

    private fun show() {
        val state = ToolkitUiState(
            catalog = Catalog(1, "", emptyList(), emptyList(), emptyList(), emptyList()),
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
            history = rows,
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
    }

    @Test
    fun aSearchWithoutAccentsAndAnActionPillFilterTheRows() {
        show()

        compose.onNodeWithTag("search.field").performTextInput("reglages")
        compose.onNodeWithTag("journal.entry.a").assertExists()
        compose.onNodeWithTag("journal.entry.b").assertDoesNotExist()
        compose.onNodeWithTag("journal.entry.c").assertDoesNotExist()

        compose.onNodeWithTag("search.field").performTextClearance()
        compose.onNodeWithTag("filter.REVERTED").performClick()
        compose.onNodeWithTag("journal.entry.b").assertExists()
        compose.onNodeWithTag("journal.entry.a").assertDoesNotExist()
        compose.onNodeWithTag("journal.entry.c").assertDoesNotExist()
        compose.onNodeWithText("1 modification(s)").assertExists()
    }

    @Test
    fun noResultOffersToClearEveryFilter() {
        show()
        compose.onNodeWithTag("search.field").performTextInput("zzz")
        compose.onNodeWithTag("journal.no-results").assertExists()
        compose.onNodeWithText("Effacer les filtres").performClick()
        compose.onNodeWithTag("journal.entry.a").assertExists()
        compose.onNodeWithTag("journal.entry.b").assertExists()
        compose.onNodeWithTag("journal.entry.c").assertExists()
    }
}
