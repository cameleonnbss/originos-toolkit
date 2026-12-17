package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The per-app search in Refresh survives a rotation, a look change or a new locale. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class RefreshRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val apps = listOf(
        AppEntry("com.example.camera", "Caméra"),
        AppEntry("com.example.maps", "Cartes"),
        AppEntry("com.example.notes", "Notes"),
    )

    private val state = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(),
        apps = apps,
    )

    @Test
    fun theRefreshSearchSurvivesARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                RefreshScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithTag("search.field").performScrollTo().performTextInput("Caméra")
        compose.onNodeWithTag("refresh.app.com.example.camera").assertExists()
        compose.onNodeWithTag("refresh.app.com.example.maps").assertDoesNotExist()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("search.field").assertTextContains("Caméra")
        compose.onNodeWithTag("refresh.app.com.example.camera").assertExists()
        compose.onNodeWithTag("refresh.app.com.example.maps").assertDoesNotExist()
    }
}
