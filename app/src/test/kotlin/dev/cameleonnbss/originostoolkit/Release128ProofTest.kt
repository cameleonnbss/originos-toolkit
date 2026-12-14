package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.UpdateBanner
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DiagnosticScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/** French renders of the 1.28 Diagnostic page, absent and present, and the update row. */
class Release128ProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 1500,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun status(present: Boolean) = DiagnosticStatus(
        helper = ShizukuState(binderAlive = present, permissionGranted = present),
        helperVersion = if (present) 13 else null,
        helperUid = if (present) 2000 else null,
        appVersion = "1.28.0",
        appVersionCode = 41,
        androidRelease = "15",
        sdk = 35,
        permissions = DiagnosticPermissions(
            writeSettings = true,
            usageAccess = present,
            overlay = false,
            notificationAccess = true,
        ),
    )

    @Test
    fun theDiagnosticPageAndTheUpdateRowInFrench() {
        paparazzi.snapshot(name = "diag-absent-fr") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AuraBackground(Modifier.fillMaxSize()) {
                    DiagnosticScreen(status(false), report = { "" }, onReconnect = {})
                }
            }
        }
        paparazzi.snapshot(name = "diag-present-fr") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AuraBackground(Modifier.fillMaxSize()) {
                    DiagnosticScreen(status(true), report = { "" }, onReconnect = {})
                }
            }
        }

        val state = ToolkitUiState(
            catalog = AppContainer(paparazzi.context).catalog,
            updateBanner = UpdateBanner("1.29.0", "https://github.com/cameleonnbss/originos-toolkit/releases"),
        )
        paparazzi.snapshot(name = "dashboard-update-fr") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AuraBackground(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        DashboardScreen(
                            state = state,
                            viewModel = mock(ToolkitViewModel::class.java),
                            onNavigate = {},
                            onOpenUrl = {},
                            onRequestOverlayAccess = {},
                            onRequestUsageAccess = {},
                            onOpenHelp = {},
                        )
                    }
                }
            }
        }
    }
}
