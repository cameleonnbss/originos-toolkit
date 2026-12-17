package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Island playground keeps the edits, template and progress on rotation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class IslandPreviewRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun playgroundEditsSurviveARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                OriginIslandScreen()
            }
        }

        compose.onNodeWithTag("island.title")
            .performScrollTo()
            .performTextClearance()
        compose.onNodeWithTag("island.title").performTextInput("Mon île")
        compose.onNodeWithTag("island.content")
            .performScrollTo()
            .performTextClearance()
        compose.onNodeWithTag("island.content").performTextInput("Lecture en cours")
        compose.onNodeWithTag("island.template.progress")
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag("island.progress")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { set -> set(80f) }

        compose.onNodeWithText(context.getString(R.string.island_progress_value, 80))
            .assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("island.title").assertTextContains("Mon île")
        compose.onNodeWithTag("island.content").assertTextContains("Lecture en cours")
        compose.onNodeWithTag("island.template.progress").assertIsSelected()
        compose.onNodeWithText(context.getString(R.string.island_progress_value, 80))
            .assertExists()
    }
}
