package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.TweakFilter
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

/** The empty page must offer the one tap that brings the list back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class EmptyStateUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val tweak = Tweak(
        id = "fixture",
        name = "Fixture visible",
        category = "test",
        summary = "A fixture.",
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

    private val state = ToolkitUiState(
        catalog = Catalog(
            version = 1,
            updatedAt = "",
            categories = listOf(Category("test", "Test", "", "")),
            tweaks = listOf(tweak),
            profiles = emptyList(),
            awesome = emptyList(),
        ),
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
    )

    private fun show(initialQuery: String = "", initialFilter: TweakFilter? = null) {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                    initialQuery = initialQuery,
                    initialFilter = initialFilter,
                )
            }
        }
    }

    @Test
    fun aSearchWithNoMatchOffersToClearIt() {
        show(initialQuery = "zzzz")
        compose.onNodeWithTag("tweaks.empty-query").assertExists()
        compose.onNodeWithText(context.getString(R.string.tweaks_search_clear)).performClick()

        compose.onNodeWithTag("tweaks.empty-query").assertDoesNotExist()
        compose.onNodeWithText("Fixture visible").assertExists()
    }

    @Test
    fun aFilterWithNoMatchOffersToResetEveryFilter() {
        show(initialFilter = TweakFilter.FAVORITES)
        compose.onNodeWithTag("tweaks.empty-filter").assertExists()
        compose.onNodeWithText(context.getString(R.string.tweaks_reset_filters)).performClick()

        compose.onNodeWithTag("tweaks.empty-filter").assertDoesNotExist()
        compose.onNodeWithText("Fixture visible").assertExists()
    }
}
