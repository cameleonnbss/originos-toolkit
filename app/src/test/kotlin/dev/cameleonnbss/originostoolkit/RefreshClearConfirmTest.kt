package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Clearing every per-app rate asks first, and cancelling writes nothing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class RefreshClearConfirmTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val state = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        apps = listOf(
            AppEntry("com.example.camera", "Caméra"),
            AppEntry("com.example.maps", "Cartes"),
        ),
        perAppRates = mapOf(
            "com.example.camera" to 144,
            "com.example.maps" to 60,
        ),
        supportedRates = listOf(60f, 120f, 144f),
    )

    private fun mount(viewModel: ToolkitViewModel) {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                RefreshScreen(
                    state = state,
                    viewModel = viewModel,
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }
    }

    @Test
    fun clearingAllRatesAsksForConfirmation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        mount(viewModel)

        compose.onNodeWithTag("refresh.clear").performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.refresh_clear_confirm_title))
            .assertExists()
        compose.onNodeWithText(
            context.resources.getQuantityString(R.plurals.refresh_clear_confirm_body, 2, 2),
        ).assertExists()
        verify(viewModel, never()).clearPerAppRates()

        compose.onNodeWithTag("refresh.clear.cancel").performClick()
        compose.onNodeWithText(context.getString(R.string.refresh_clear_confirm_title))
            .assertDoesNotExist()
        verify(viewModel, never()).clearPerAppRates()

        compose.onNodeWithTag("refresh.clear").performScrollTo().performClick()
        compose.onNodeWithTag("refresh.clear.confirm").performClick()
        verify(viewModel).clearPerAppRates()
        compose.onNodeWithText(context.getString(R.string.refresh_clear_confirm_title))
            .assertDoesNotExist()
    }

    @Test
    fun withoutOverridesThereIsNoClearAction() {
        val viewModel = mock(ToolkitViewModel::class.java)
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                RefreshScreen(
                    state = state.copy(perAppRates = emptyMap()),
                    viewModel = viewModel,
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithTag("refresh.clear").assertDoesNotExist()
        verifyNoInteractions(viewModel)
    }
}
