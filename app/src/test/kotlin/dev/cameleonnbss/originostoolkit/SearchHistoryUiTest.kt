package dev.cameleonnbss.originostoolkit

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

/** An empty search field must show the last searches, and one tap must reuse one. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class SearchHistoryUiTest {

    @get:Rule
    val compose = createComposeRule()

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
        recentSearches = listOf("refresh", "density", "privacy"),
    )

    private fun show(viewModel: ToolkitViewModel) {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(state = state, viewModel = viewModel, onOpenHelp = {})
            }
        }
    }

    @Test
    fun aRecentChipFillsTheEmptyField() {
        show(mock(ToolkitViewModel::class.java))
        compose.onNodeWithTag("search.recent.0").performClick()
        compose.onNodeWithTag("search.field").assertTextContains("refresh")
    }

    @Test
    fun theClearButtonEmptiesTheHistory() {
        val viewModel = mock(ToolkitViewModel::class.java)
        show(viewModel)
        compose.onNodeWithTag("search.recent.clear").performClick()
        verify(viewModel).clearSearchHistory()
    }
}
