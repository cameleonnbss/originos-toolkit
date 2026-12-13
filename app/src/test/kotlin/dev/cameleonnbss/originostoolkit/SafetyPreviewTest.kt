package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.DangerConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.screens.EmergencyRollbackScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class SafetyPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 1800,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun journal(): List<JournalEntry> = listOf(
        JournalEntry(
            tweakId = "density-compact",
            name = "Increase screen real estate (density −10 %)",
            appliedAt = "2026-12-13T11:40:00",
            inverse = listOf(
                Action(
                    "settings_put",
                    mapOf("ns" to "system", "key" to "display_density_forced", "value" to "460"),
                ),
            ),
        ),
        JournalEntry(
            tweakId = "max-cached-processes",
            name = "Keep more apps warm (cached processes ×2)",
            appliedAt = "2026-12-13T11:30:00",
            inverse = listOf(
                Action(
                    "device_config_delete",
                    mapOf("ns" to "activity_manager", "key" to "max_cached_processes"),
                ),
            ),
        ),
    )

    private fun state() = ToolkitUiState(
        catalog = AppContainer(paparazzi.context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        journal = journal(),
        packagesLoaded = true,
    )

    @Test
    fun dangerousTweakExplainsTheRiskAndTheWayBack() {
        val tweak = AppContainer(paparazzi.context).catalog.tweak("density-compact")
        assertNotNull(tweak)
        paparazzi.snapshot(name = "danger-confirm") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    DangerConfirmDialog(
                        tweak = requireNotNull(tweak),
                        onConfirm = {},
                        onDismiss = {},
                    )
                }
            }
        }
    }

    @Test
    fun emergencyRollbackListsEveryChangeFirst() {
        paparazzi.snapshot(name = "emergency-rollback") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    EmergencyRollbackScreen(
                        state = state(),
                        viewModel = mock(ToolkitViewModel::class.java),
                        onBack = {},
                        onOpenHelp = {},
                    )
                }
            }
        }
    }

    @Test
    fun appliedTweakThatNeedsARestartSaysSo() {
        val appState = state()
        paparazzi.snapshot(name = "reboot-required") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = appState,
                        viewModel = mock(ToolkitViewModel::class.java),
                        onOpenHelp = {},
                        initialQuery = "cached",
                    )
                }
            }
        }
    }
}
