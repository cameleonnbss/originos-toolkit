package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.HelpScreen
import dev.cameleonnbss.originostoolkit.ui.screens.LookSelectorSection
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The three new surfaces as TalkBack sees them.
 *
 * A screenshot can prove that a label is on screen; it cannot prove that the
 * label is attached to the control, that only one useful name is read, or that
 * the reading order follows the visual order. Compose's merged semantics tree
 * is what TalkBack consumes, so these tests query that tree directly.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w320dp-h2000dp-xhdpi")
class NewScreensAccessibilityTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val catalog get() = AppContainer(context).catalog

    private fun assertTopOrder(vararg tags: String) {
        val tops = tags.map { tag ->
            compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
        }
        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun consoleReadsInputThenRunThenHistory() {
        val state = ToolkitUiState(
            catalog = catalog,
            shizuku = ShizukuState(),
            console = listOf(
                ConsoleRun(
                    command = "settings get system peak_refresh_rate",
                    stdout = "144.0",
                    exitCode = 0,
                    durationMs = 12,
                    atMillis = 1_766_000_000_000,
                ),
                ConsoleRun(
                    command = "pm disable-user --user 0 com.vivo.browser",
                    stderr = "java.lang.SecurityException: Shell does not have permission to access user 0",
                    exitCode = 255,
                    durationMs = 84,
                    atMillis = 1_766_000_060_000,
                ),
            ),
        )
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                ConsoleScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenUrl = {},
                    onOpenHelp = {},
                )
            }
        }

        // The field is named even after the placeholder is gone.
        compose.onNodeWithTag("console.command").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText),
        )
        compose.onNodeWithTag("console.command")
            .assertTextContains(context.getString(R.string.console_command_label))
        compose.onNodeWithTag("console.run").assertTextContains(
            context.getString(R.string.console_run),
        )
        compose.onNodeWithContentDescription(context.getString(R.string.console_run))
            .assertExists()

        // Every run says both facts in one line, success or failure.
        compose.onNodeWithTag("console.entry.status.0")
            .assertTextContains(context.getString(R.string.console_exit_code, 0), substring = true)
        compose.onNodeWithTag("console.entry.status.0")
            .assertTextContains(context.getString(R.string.console_duration, "12 ms"), substring = true)
        compose.onNodeWithTag("console.entry.status.1")
            .assertTextContains(context.getString(R.string.console_exit_code, 255), substring = true)
        compose.onNodeWithText(context.getString(R.string.console_error_label)).assertExists()
        compose.onNodeWithText(
            "java.lang.SecurityException: Shell does not have permission to access user 0",
        ).assertExists()

        assertTopOrder("console.command", "console.run", "console.history")
    }

    @Test
    fun helpReadsWhatThenRiskThenReturnForOneTweak() {
        val state = ToolkitUiState(catalog = catalog)
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                HelpScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenUrl = {},
                    onBack = {},
                )
            }
        }

        compose.onNodeWithTag("help.list")
            .performScrollToNode(hasTestTag("help.tweak.density-compact"))
        compose.onNodeWithTag("help.title.density-compact").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading),
        )
        // Each of the three questions is attached to this entry, not merely
        // somewhere on the page.
        compose.onNodeWithTag("help.what.density-compact")
            .assertTextContains(context.getString(R.string.help_what))
        compose.onNodeWithTag("help.risk.density-compact")
            .assertTextContains(context.getString(R.string.help_risk))
        compose.onNodeWithTag("help.return.density-compact")
            .assertTextContains(context.getString(R.string.help_how_back))

        // The warning and the way back are the localized ones, not the raw
        // English catalog data, for the tweaks the app guards.
        compose.onNodeWithText(
            context.getString(requireNotNull(DangerCopy.warningRes("density-compact"))),
        ).assertExists()
        compose.onNodeWithText(
            context.getString(requireNotNull(DangerCopy.recoveryRes("density-compact"))),
        ).assertExists()

        assertTopOrder(
            "help.title.density-compact",
            "help.what.density-compact",
            "help.risk.density-compact",
            "help.return.density-compact",
        )
    }

    @Test
    fun lookSelectorIsOneRadioGroupWithThreeNamedChoices() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.GLASS, ThemeMode.LIGHT) {
                LookSelectorSection(selected = ThemeStyle.GLASS, onSelect = {})
            }
        }

        compose.onNodeWithTag("look.picker").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup),
        )
        ThemeStyle.values().forEach { style ->
            compose.onNodeWithTag("look.option." + style.id)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assertTextContains(context.getString(styleLabel(style)))
                .assertTextContains(context.getString(styleBlurb(style)))
        }
        compose.onNodeWithTag("look.option.glass").assertIsSelected()
        compose.onNodeWithTag("look.option.origin").assertIsNotSelected()
        compose.onNodeWithTag("look.option.expressive").assertIsNotSelected()

        assertTopOrder(
            "look.option.origin",
            "look.option.expressive",
            "look.option.glass",
        )
    }

    private fun styleLabel(style: ThemeStyle): Int = when (style) {
        ThemeStyle.ORIGIN -> R.string.prefs_style_origin
        ThemeStyle.EXPRESSIVE -> R.string.prefs_style_expressive
        ThemeStyle.GLASS -> R.string.prefs_style_glass
    }

    private fun styleBlurb(style: ThemeStyle): Int = when (style) {
        ThemeStyle.ORIGIN -> R.string.prefs_style_origin_desc
        ThemeStyle.EXPRESSIVE -> R.string.prefs_style_expressive_desc
        ThemeStyle.GLASS -> R.string.prefs_style_glass_desc
    }
}
