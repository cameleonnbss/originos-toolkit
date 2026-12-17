package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.AwesomeEntry
import dev.cameleonnbss.originostoolkit.core.model.AwesomeSection
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Discover is searchable and keeps its query and no-root filter on rotation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class AwesomeSearchUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = emptyList(),
        tweaks = emptyList(),
        profiles = emptyList(),
        awesome = listOf(
            AwesomeSection(
                id = "tools",
                name = "Outils",
                blurb = "La boîte à outils",
                entries = listOf(
                    AwesomeEntry(
                        name = "Shizuku Runner",
                        repo = "example/shizuku-runner",
                        url = "https://github.com/example/shizuku-runner",
                        access = "shizuku",
                        description = "Lance des commandes privilégiées.",
                        tags = emptyList(),
                    ),
                    AwesomeEntry(
                        name = "ADB Helper",
                        repo = "example/adb-helper",
                        url = "https://github.com/example/adb-helper",
                        access = "adb",
                        description = "Pilote le téléphone depuis un PC.",
                        tags = emptyList(),
                    ),
                    AwesomeEntry(
                        name = "Root Optimizer",
                        repo = "example/root-optimizer",
                        url = "https://github.com/example/root-optimizer",
                        access = "root",
                        description = "Demande root.",
                        tags = emptyList(),
                    ),
                ),
            ),
        ),
    )

    private val state = ToolkitUiState(catalog = catalog)

    @Test
    fun searchNarrowsTheIndexAndCountsWhatIsShown() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AwesomeScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenUrl = {},
                )
            }
        }

        compose.onNodeWithText("Shizuku Runner").assertExists()
        compose.onNodeWithText("ADB Helper").assertExists()
        compose.onNodeWithText("Root Optimizer").assertExists()
        compose.onNodeWithTag("discover.count")
            .assertTextContains(context.getString(R.string.discover_showing, 3, 3))

        compose.onNodeWithTag("search.field").performScrollTo().performTextInput("shizuku")
        compose.onNodeWithText("Shizuku Runner").assertExists()
        compose.onNodeWithText("ADB Helper").assertDoesNotExist()
        compose.onNodeWithText("Root Optimizer").assertDoesNotExist()
        compose.onNodeWithTag("discover.count")
            .assertTextContains(context.getString(R.string.discover_showing, 1, 3))

        compose.onNodeWithTag("search.field").performTextClearance()
        compose.onNodeWithTag("search.field").performTextInput("introuvable")
        compose.onNodeWithText(context.getString(R.string.discover_no_match)).assertExists()
        compose.onNodeWithTag("discover.count")
            .assertTextContains(context.getString(R.string.discover_showing, 0, 3))
    }

    @Test
    fun searchAndNoRootFilterSurviveARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.GLASS, ThemeMode.DARK) {
                AwesomeScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenUrl = {},
                )
            }
        }

        compose.onNodeWithTag("search.field").performScrollTo().performTextInput("helper")
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("ADB Helper").assertExists()
        compose.onNodeWithText("Root Optimizer").assertDoesNotExist()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("search.field").assertTextContains("helper")
        compose.onNode(isToggleable()).assertIsOn()
        compose.onNodeWithText("ADB Helper").assertExists()
        compose.onNodeWithText("Root Optimizer").assertDoesNotExist()
    }
}
