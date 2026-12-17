package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsProperties
import org.junit.Assert.assertEquals
import dev.cameleonnbss.originostoolkit.core.AppContainer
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
import org.mockito.Mockito.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The console keeps a typed command on rotation and refuses sends while busy. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class ConsoleInputRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val readyState = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
    )

    private fun mount(
        state: ToolkitUiState = readyState,
        viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java),
    ) {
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
    fun typedCommandSurvivesARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                ConsoleScreen(
                    state = readyState,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenUrl = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithTag("console.command")
            .performScrollTo()
            .performTextInput("getprop ro.vivo.os.version")
        compose.onNodeWithTag("console.command")
            .assertTextContains("getprop ro.vivo.os.version")
        compose.onNodeWithTag("console.run").assertIsEnabled()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("console.command")
            .assertTextContains("getprop ro.vivo.os.version")
        compose.onNodeWithTag("console.run").assertIsEnabled()
    }

    @Test
    fun runSendsTheCommandOnceAndClearsTheField() {
        val viewModel = mock(ToolkitViewModel::class.java)
        mount(viewModel = viewModel)

        compose.onNodeWithTag("console.run").assertIsNotEnabled()
        compose.onNodeWithTag("console.command").performTextInput("wm size")
        compose.onNodeWithTag("console.run").performScrollTo().performClick()

        verify(viewModel).runConsoleCommand("wm size")
        val remaining = compose.onNodeWithTag("console.command").fetchSemanticsNode()
            .config[SemanticsProperties.EditableText].text
        assertEquals("", remaining)
        compose.onNodeWithTag("console.run").assertIsNotEnabled()
    }

    @Test
    fun busyStateDisablesEverySendPath() {
        val viewModel = mock(ToolkitViewModel::class.java)
        mount(state = readyState.copy(busy = true), viewModel = viewModel)

        compose.onNodeWithTag("console.command").performScrollTo().performTextInput("wm size")
        compose.onNodeWithTag("console.run").assertIsNotEnabled()
        compose.onNodeWithContentDescription(context.getString(R.string.console_run))
            .assertIsNotEnabled()
        compose.onNodeWithTag("console.quick.0").assertIsNotEnabled()

        compose.onNodeWithTag("console.command").performImeAction()
        compose.onNodeWithTag("console.quick.0").performClick()
        verify(viewModel, never()).runConsoleCommand(anyString())
    }
}
