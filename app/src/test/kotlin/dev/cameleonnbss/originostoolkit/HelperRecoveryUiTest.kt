package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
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

/** When the helper fails, Home names the reason and offers the real retry. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class HelperRecoveryUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun homeShowsTheHelperFailureAndItsRestartLinkCallsTheViewModel() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val reason = "Shizuku's shell helper did not answer within 8 s."
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DashboardScreen(
                    state = ToolkitUiState(
                        catalog = AppContainer(context).catalog,
                        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                        writeSettingsGranted = true,
                        helperError = reason,
                    ),
                    viewModel = viewModel,
                    onNavigate = {},
                    onOpenUrl = {},
                    onRequestOverlayAccess = {},
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithText(reason).assertExists()
        compose.onNodeWithText(context.getString(R.string.dash_restart_helper))
            .performScrollTo()
            .performClick()
        verify(viewModel).retryHelper()
    }
}
