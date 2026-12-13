package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every filter has a test and a sentence for the case where it matches nothing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class TweaksFilterUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val shellTweak = Tweak(
        id = "fixture",
        name = "Fixture shell",
        category = "test",
        summary = "A shell-only fixture.",
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SHIZUKU,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(Action("pm_disable", mapOf("pkg" to "com.example.fixture"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = listOf(Category("test", "Test", "", "")),
        tweaks = listOf(shellTweak),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val state = ToolkitUiState(
        catalog = catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
    )

    private fun show(mockViewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java)) {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = mockViewModel,
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }
    }

    @Test
    fun eachFilterShowsItsOwnEmptyState() {
        show()

        compose.onNodeWithText(context.getString(R.string.tweaks_filter_no_shizuku)).performClick()
        compose.onNodeWithText(
            context.getString(R.string.tweaks_filter_empty_no_shizuku),
        ).assertExists()

        compose.onNodeWithText(context.getString(R.string.tweaks_filter_favorites)).performClick()
        compose.onNodeWithText(
            context.getString(R.string.tweaks_filter_empty_favorites),
        ).assertExists()

        compose.onNodeWithText(context.getString(R.string.tweaks_filter_applied)).performClick()
        compose.onNodeWithText(
            context.getString(R.string.tweaks_filter_empty_applied),
        ).assertExists()
    }

    @Test
    fun theStarIsAnAccessibleFavoriteAction() {
        val viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java)
        show(viewModel)

        compose.onNodeWithTag("tweak.favorite.fixture").performClick()
        verify(viewModel).toggleFavorite("fixture")
    }
}
