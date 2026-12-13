package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.help.TweakHelp
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.LookSelectorSection
import dev.cameleonnbss.originostoolkit.ui.screens.TweakHelpEntry
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * Renders of the three pages this lot added or completed.
 *
 * These are real layouts, not mock-ups: every one mounts the composable the
 * screen mounts, with the real catalog and real history rows. The screenshot is
 * the visual proof; the semantics test next to it is the TalkBack proof.
 */
class NewScreensProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            // Tall enough for the whole first screen, short enough that the
            // 1000 px output is not a 114 px-wide sliver.
            screenHeight = 2200,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 2f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun catalog() = AppContainer(paparazzi.context).catalog

    private fun consoleState() = ToolkitUiState(
        catalog = catalog(),
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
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

    @Test
    fun consoleShowsOutputCodeAndDuration() {
        // Each test sets its own frame: `unsafeUpdateConfig` lives on the rule,
        // and JUnit does not promise an order between these methods.
        paparazzi.unsafeUpdateConfig(
            DeviceConfig.PIXEL_5.copy(
                screenWidth = 320,
                screenHeight = 2200,
                xdpi = 160,
                ydpi = 160,
                density = Density(160),
                fontScale = 2f,
                locale = "fr",
            ),
        )
        paparazzi.snapshot(name = "console-proof-fr-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    ConsoleScreen(
                        state = consoleState(),
                        viewModel = mock(ToolkitViewModel::class.java),
                        onOpenUrl = {},
                        onOpenHelp = {},
                    )
                }
            }
        }
    }

    @Test
    fun helpShowsOneCompleteTweakEntry() {
        // A guarded tweak with a compact enough entry to fit in one render: its
        // warning, its recovery and the reboot-free path are all in the frame.
        val section = TweakHelp.section(
            requireNotNull(catalog().tweak("enable-wireless-debugging")),
        )
        paparazzi.unsafeUpdateConfig(
            DeviceConfig.PIXEL_5.copy(
                screenWidth = 320,
                screenHeight = 1800,
                xdpi = 160,
                ydpi = 160,
                density = Density(160),
                fontScale = 2f,
                locale = "fr",
            ),
        )
        paparazzi.snapshot(name = "help-tweak-fr-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        TweakHelpEntry(section = section, focused = true)
                    }
                }
            }
        }
    }

    @Test
    fun lookSelectorShowsTheChosenLook() {
        // The selector is short; a shorter frame keeps the render wide enough
        // to read the three descriptions.
        paparazzi.unsafeUpdateConfig(
            DeviceConfig.PIXEL_5.copy(
                screenWidth = 320,
                screenHeight = 1400,
                xdpi = 160,
                ydpi = 160,
                density = Density(160),
                fontScale = 2f,
                locale = "fr",
            ),
        )
        paparazzi.snapshot(name = "look-selector-fr-320-2x") {
            ToolkitTheme(ThemeStyle.GLASS, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        LookSelectorSection(selected = ThemeStyle.GLASS, onSelect = {})
                    }
                }
            }
        }
    }
}
