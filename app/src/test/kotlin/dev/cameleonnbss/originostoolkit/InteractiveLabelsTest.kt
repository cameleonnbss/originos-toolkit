package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
import dev.cameleonnbss.originostoolkit.ui.screens.QuickPanel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * TalkBack labels are asserted on the semantics tree, not on a promise.
 *
 * A generic "Add to favourites" does not say which of ninety rows the star
 * belongs to, and a filter without `selected` is announced as an ordinary
 * button every time. Both are checked here with the same node the screen
 * service reads.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class InteractiveLabelsTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val tweak = Tweak(
        id = "fixture",
        name = "Fixture visible",
        category = "display",
        summary = "Un réglage de test.",
        details = "Détails du réglage.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action(
                "settings_put",
                mapOf("ns" to "system", "key" to "fixture", "value" to "1"),
            ),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val state = ToolkitUiState(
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
    )

    private fun showTweaks() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }
    }

    @Test
    fun searchStarApplyAndCommandsSayWhatTheyDo() {
        showTweaks()

        compose.onNodeWithTag("search.field").assertContentDescriptionEquals(
            context.getString(R.string.tweaks_search_hint),
        )

        compose.onNodeWithTag("tweak.favorite.fixture").assertContentDescriptionEquals(
            context.getString(R.string.tweaks_favorite_add_named, tweak.name),
        )

        compose.onNodeWithTag("tweak.header.fixture").performClick()
        compose.onNodeWithTag("tweak.apply.fixture").assertContentDescriptionEquals(
            context.getString(R.string.tweaks_apply_named, tweak.name),
        )
        compose.onNodeWithTag("tweak.commands.fixture").assertContentDescriptionEquals(
            context.getString(R.string.tweaks_commands_named, tweak.name),
        )

        compose.onNodeWithTag("filter.FAVORITES").performClick()
        compose.onNodeWithTag("filter.FAVORITES").assertIsSelected()
        assertTrue(
            "the raw id must not be the spoken label",
            context.getString(R.string.tweaks_apply_named, tweak.name) != "tweak.apply.fixture",
        )
    }

    @Test
    fun quickTilesHaveAUsefulTextLabelAndAClickAction() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.GLASS, ThemeMode.DARK) {
                QuickPanel(onNavigate = {})
            }
        }

        listOf("tweaks", "refresh", "debloat", "originisland").forEach { route ->
            compose.onNodeWithTag("quick.$route")
                .assertHasClickAction()
                .assertTextContains(
                    context.getString(
                        when (route) {
                            "tweaks" -> R.string.dash_tile_tweaks
                            "refresh" -> R.string.dash_tile_refresh
                            "debloat" -> R.string.dash_tile_debloat
                            else -> R.string.dash_tile_island
                        },
                    ),
                )
        }
    }

    @Test
    fun theCollapsedDetailsControlNamesTheTweak() {
        showTweaks()

        compose.onNodeWithTag("tweak.details.fixture", useUnmergedTree = true)
            .assertContentDescriptionEquals(
                context.getString(R.string.tweaks_details_show_named, tweak.name),
            )

        compose.onNodeWithTag("tweak.header.fixture").performClick()
        compose.onNodeWithTag("tweak.details.fixture", useUnmergedTree = true)
            .assertContentDescriptionEquals(
                context.getString(R.string.tweaks_details_hide_named, tweak.name),
            )
    }
}
