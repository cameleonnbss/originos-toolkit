package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.AwesomeEntry
import dev.cameleonnbss.originostoolkit.core.model.AwesomeSection
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileFilesScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every list that can filter down to nothing must say so and offer a way out. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class EmptyScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun catalog(
        awesome: List<AwesomeSection> = listOf(
            AwesomeSection(
                id = "tools",
                name = "Outils",
                blurb = "",
                entries = listOf(
                    AwesomeEntry(
                        name = "Outil root",
                        repo = "example/rooted",
                        url = "https://github.com/example/rooted",
                        access = "root",
                        description = "Demande root.",
                        tags = emptyList(),
                    ),
                ),
            ),
        ),
    ) = Catalog(
        version = 1,
        updatedAt = "",
        categories = emptyList(),
        tweaks = emptyList(),
        profiles = emptyList(),
        awesome = awesome,
    )

    @Test
    fun theNoRootFilterSaysWhenNothingIsLeftAndLetsYouClearIt() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AwesomeScreen(
                    state = ToolkitUiState(catalog = catalog()),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenUrl = {},
                )
            }
        }
        compose.onNodeWithText("Outil root").assertExists()
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Outil root").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.discover_no_root_empty)).assertExists()

        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Outil root").assertExists()
    }

    @Test
    fun profileFilesSaysWhenTheCatalogHasNoProfile() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.GLASS, ThemeMode.LIGHT) {
                ProfileFilesScreen(
                    state = ToolkitUiState(catalog = catalog(awesome = emptyList())),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.profiles_export_empty)).assertExists()
        compose.onNodeWithText(context.getString(R.string.profiles_import)).assertExists()
    }
}
