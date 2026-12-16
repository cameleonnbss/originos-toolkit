package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class TweakMenuTest {

    @get:Rule
    val compose = createComposeRule()

    private val tweak = Tweak(
        id = "fixture",
        name = "Fixture menu",
        category = "display",
        summary = "Un réglage de test.",
        details = "Détails du réglage.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private fun show(
        applied: Boolean = false,
        favorite: Boolean = false,
        viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java),
    ) {
        val state = ToolkitUiState(
            catalog = Catalog(
                version = 1,
                updatedAt = "",
                categories = listOf(Category("display", "Affichage", "", "")),
                tweaks = listOf(tweak),
                profiles = emptyList(),
                awesome = emptyList(),
            ),
            shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
            writeSettingsGranted = true,
            favorites = if (favorite) setOf(tweak.id) else emptySet(),
            journal = if (applied) {
                listOf(JournalEntry(tweak.id, tweak.name, "2026-12-14T12:00:00", emptyList()))
            } else {
                emptyList()
            },
        )
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }
    }

    private fun openMenu() {
        compose.onNodeWithTag("tweak.header.fixture").performTouchInput { longClick() }
    }

    @Test
    fun theMenuOffersApplyAndAddWhenTheTweakIsOff() {
        val viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java)
        show(viewModel = viewModel)
        openMenu()

        compose.onNodeWithTag("tweak.menu.fixture").assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.PaneTitle,
                "Actions pour ${tweak.name}",
            ),
        )
        compose.onNodeWithText("Appliquer").assertExists()
        compose.onNodeWithText("Ajouter aux favoris").assertExists()
        compose.onNodeWithText("Voir le détail").assertExists()

        compose.onNodeWithTag("tweak.menu.action.fixture").performClick()
        verify(viewModel).applyTweak(tweak)
    }

    @Test
    fun theMenuOffersRemoveWhenTheTweakIsOnAndFavorite() {
        show(applied = true, favorite = true)
        openMenu()

        compose.onNodeWithText("Retirer").assertExists()
        compose.onNodeWithText("Retirer des favoris").assertExists()
        compose.onNodeWithText("Appliquer").assertDoesNotExist()
        compose.onNodeWithText("Voir le détail").assertExists()
    }

    @Test
    fun aLongPressIsAnnouncedWithTheTweakName() {
        show()
        val header = compose.onNodeWithTag("tweak.header.fixture").fetchSemanticsNode()
        val action = header.config[SemanticsActions.OnLongClick]
        org.junit.Assert.assertEquals(
            "Ouvrir le menu d’actions pour ${tweak.name}",
            action.label,
        )
        openMenu()
        compose.onNodeWithTag("tweak.menu.fixture").assertExists()
    }
}
