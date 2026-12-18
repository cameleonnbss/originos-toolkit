package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.OriginIsland
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A picked app's `template ›` label opens the template chooser. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class IslandTemplateChooserTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun theTemplateLabelOpensTheChooserAndTheChoiceIsSaved() {
        val pkg = context.packageName
        val prefs = Prefs(context).apply {
            islandRecastEnabled = true
            setIslandApps(listOf(pkg))
            setIslandTemplate(pkg, OriginIsland.OriginIslandTemplate.CAPSULE.id)
        }
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                OriginIslandScreen()
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("island.template.open.$pkg")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithTag("island.template.open.$pkg").performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.island_template_pick_title)).assertExists()
        assertTrue("opening the chooser must keep the app picked", pkg in prefs.islandApps())

        compose.onNodeWithTag("island.template.option.progress").performClick()

        assertEquals(
            OriginIsland.OriginIslandTemplate.PROGRESS.id,
            prefs.islandAppTemplates()[pkg],
        )
        compose.onNodeWithText(context.getString(R.string.island_template_pick_title))
            .assertDoesNotExist()
    }

    @Test
    fun theTemplateChooserStaysOpenAcrossARecreation() {
        val pkg = context.packageName
        Prefs(context).apply {
            islandRecastEnabled = true
            setIslandApps(listOf(pkg))
        }
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                OriginIslandScreen()
            }
        }

        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("island.template.open.$pkg")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithTag("island.template.open.$pkg").performScrollTo().performClick()
        compose.onNodeWithTag("island.template.option.progress").assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("island.template.option.progress").assertExists()
    }
}
