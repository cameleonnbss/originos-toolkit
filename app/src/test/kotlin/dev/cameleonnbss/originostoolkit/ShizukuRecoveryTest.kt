package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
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
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuFailure
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuFailureDetector
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The three honest failure states, on the screen that runs commands.
 *
 * Each one must name what happened and offer both next steps. The Retry action
 * is checked through the view-model: a button that only looks right is not a
 * retry.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w320dp-h2400dp-xhdpi")
class ShizukuRecoveryTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val catalog get() = AppContainer(context).catalog

    private fun failedRun(message: String) = ConsoleRun(
        command = "settings get global window_animation_scale",
        stderr = message,
        exitCode = 126,
        durationMs = 4,
        atMillis = 1_766_000_000_000,
    )

    private fun show(state: ToolkitUiState, viewModel: ToolkitViewModel) {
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
    fun detectorNamesTheThreeFailures() {
        assertEquals(
            ShizukuFailure.NOT_RUNNING,
            ShizukuFailureDetector.detect(
                failedRun("Shizuku is not running, or this app is not authorised yet."),
            ),
        )
        assertEquals(
            ShizukuFailure.CONNECTION_LOST,
            ShizukuFailureDetector.detect(
                failedRun("Shizuku's helper died mid-command (Shizuku restarted)."),
            ),
        )
        assertEquals(
            ShizukuFailure.REFUSED,
            ShizukuFailureDetector.detect(
                failedRun("Shizuku refused the call: this app is no longer authorised."),
            ),
        )
        assertNull(ShizukuFailureDetector.detect(failedRun("exit 1")))
    }

    @Test
    fun shizukuNotLaunchedExplainsAndOffersRetry() {
        val viewModel = mock(ToolkitViewModel::class.java)
        show(ToolkitUiState(catalog = catalog, shizuku = ShizukuState()), viewModel)

        compose.onNodeWithText(context.getString(R.string.shizuku_empty_title)).assertExists()
        compose.onNodeWithText(
            context.getString(R.string.shizuku_recovery_open_settings),
        ).assertExists()
        compose.onNodeWithTag("shizuku.empty.retry")
            .assertIsEnabled()
            .performClick()
        verify(viewModel).retryShizuku()
    }

    @Test
    fun lostConnectionExplainsAndRetriesTheSameCommand() {
        val command = "settings get global window_animation_scale"
        val viewModel = mock(ToolkitViewModel::class.java)
        show(
            ToolkitUiState(
                catalog = catalog,
                shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                console = listOf(
                    failedRun("Shizuku's helper died mid-command (Shizuku restarted)."),
                ),
            ),
            viewModel,
        )

        compose.onNodeWithText(
            context.getString(R.string.shizuku_recovery_lost_title),
        ).assertExists()
        compose.onNodeWithText(
            context.getString(R.string.shizuku_recovery_lost_body),
        ).assertExists()
        compose.onNodeWithTag("shizuku.failure.retry")
            .performScrollTo()
            .assertTextContains(context.getString(R.string.shizuku_recovery_retry))
            .performClick()
        verify(viewModel).retryConsoleCommand(command)
        compose.onNodeWithTag("shizuku.failure.settings").assertExists()
    }

    @Test
    fun refusedCommandExplainsAndOffersTheSettingsScreen() {
        val viewModel = mock(ToolkitViewModel::class.java)
        show(
            ToolkitUiState(
                catalog = catalog,
                shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                console = listOf(
                    failedRun("Shizuku refused the call: this app is no longer authorised."),
                ),
            ),
            viewModel,
        )

        compose.onNodeWithText(
            context.getString(R.string.shizuku_recovery_refused_title),
        ).assertExists()
        compose.onNodeWithText(
            context.getString(R.string.shizuku_recovery_refused_body),
        ).assertExists()
        compose.onNodeWithTag("shizuku.failure.retry")
            .performScrollTo()
            .performClick()
        verify(viewModel).retryConsoleCommand("settings get global window_animation_scale")
        compose.onNodeWithTag("shizuku.failure.settings")
            .assertTextContains(context.getString(R.string.shizuku_recovery_open_settings))
    }
}
