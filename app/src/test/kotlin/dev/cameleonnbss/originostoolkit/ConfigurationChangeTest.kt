package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A rotation, a light/dark switch and a language switch all recreate the
 * activity and restore the same saved instance state. This test drives that
 * exact restore, not a new screen with fresh `remember` values.
 *
 * The list comes from the saved state holder, so the interesting part is the
 * three pieces of UI state that used to be plain `remember`: the query, the
 * active category and the active filter.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class ConfigurationChangeTest {

    @get:Rule
    val compose = createComposeRule()

    private val tweak = Tweak(
        id = "fixture",
        name = "Fixture visible",
        category = "display",
        summary = "Un réglage de test qui reste dans la liste.",
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "fixture", "value" to "1")),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = listOf(
            Category("display", "Affichage", "", ""),
            Category("system", "Système", "", ""),
        ),
        tweaks = listOf(tweak),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val state = ToolkitUiState(
        catalog = catalog,
        shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
        favorites = setOf("fixture"),
    )

    @Test
    fun queryCategoryAndFilterSurviveARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }

        compose.onNodeWithTag("filter.FAVORITES").performClick()
        compose.onNodeWithTag("filter.display").performClick()
        compose.onNodeWithTag("search.field").performTextInput("Fixture")

        compose.onNodeWithTag("filter.FAVORITES").assertIsSelected()
        compose.onNodeWithTag("filter.display").assertIsSelected()
        compose.onNodeWithTag("search.field").assertTextContains("Fixture")
        compose.onNodeWithText("Fixture visible").assertExists()
        compose.onNodeWithTag("tweak.favorite.fixture").assertContentDescriptionEquals(
            RuntimeEnvironment.getApplication().getString(
                R.string.tweaks_favorite_remove_named,
                "Fixture visible",
            ),
        )

        // The same restore path as a rotation, a UI-mode change or a locale
        // change: the Activity is destroyed and the saved state is replayed.
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("filter.FAVORITES").assertIsSelected()
        compose.onNodeWithTag("filter.display").assertIsSelected()
        compose.onNodeWithTag("search.field").assertTextContains("Fixture")
        compose.onNodeWithText("Fixture visible").assertExists()
    }

    @Test
    fun aFilterWithNoResultSurvivesWithoutLosingTheQuery() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.EXPRESSIVE, ThemeMode.DARK) {
                TweaksScreen(
                    state = state.copy(favorites = emptySet()),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }

        compose.onNodeWithTag("filter.FAVORITES").performClick()
        compose.onNodeWithTag("search.field").performTextInput("introuvable")
        compose.onNodeWithText("Aucun réglage ne correspond", substring = true).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("filter.FAVORITES").assertIsSelected()
        compose.onNodeWithTag("search.field").assertTextContains("introuvable")
    }
}
