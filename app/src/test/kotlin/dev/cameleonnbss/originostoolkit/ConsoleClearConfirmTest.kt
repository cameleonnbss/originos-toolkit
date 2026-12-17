package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Clearing the console transcript asks first, and cancelling clears nothing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class ConsoleClearConfirmTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val state = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        console = listOf(
            ConsoleRun("pm list packages", stdout = "package:com.example"),
            ConsoleRun("getprop ro.vivo.os.version", stdout = "OriginOS 6"),
        ),
    )

    private fun mount(viewModel: ToolkitViewModel) {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                ConsoleScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenUrl = {},
                    onOpenHelp = {},
                )
            }
        }
    }

    @Test
    fun clearingTheConsoleAsksForConfirmation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        mount(viewModel)

        compose.onNodeWithTag("console.clear").performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.console_clear_confirm_title))
            .assertExists()
        compose.onNodeWithText(
            context.resources.getQuantityString(R.plurals.console_clear_confirm_body, 2, 2),
        ).assertExists()
        verify(viewModel, never()).clearConsole()

        compose.onNodeWithTag("console.clear.cancel").performClick()
        compose.onNodeWithText(context.getString(R.string.console_clear_confirm_title))
            .assertDoesNotExist()
        verify(viewModel, never()).clearConsole()

        compose.onNodeWithTag("console.clear").performScrollTo().performClick()
        compose.onNodeWithTag("console.clear.confirm").performClick()
        verify(viewModel).clearConsole()
        compose.onNodeWithText(context.getString(R.string.console_clear_confirm_title))
            .assertDoesNotExist()
    }
}
