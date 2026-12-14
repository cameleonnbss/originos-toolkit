package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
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

/** The two 200 % captures asked for 1.29: the main page and Diagnostic. */
class Release129ProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 4200,
            xdpi = 160,
            ydpi = 160,
            density = AndroidDensity(160),
            fontScale = 2f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun at200(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        paparazzi.snapshot(name = name) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f),
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    AuraBackground(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize()) { content() }
                    }
                }
            }
        }
    }

    @Test
    fun mainScreenAt200() = at200("main-200") {
        DashboardScreen(
            state = ToolkitUiState(
                catalog = AppContainer(paparazzi.context).catalog,
                shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                packagesLoaded = true,
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onNavigate = {},
            onOpenUrl = {},
            onRequestOverlayAccess = {},
            onRequestUsageAccess = {},
            onOpenHelp = {},
        )
    }

    @Test
    fun diagnosticAt200() = at200("diagnostic-200") {
        DiagnosticScreen(
            status = DiagnosticStatus(
                helper = ShizukuState(binderAlive = true, permissionGranted = true),
                helperVersion = 13,
                helperUid = 2000,
                appVersion = "1.29.0",
                appVersionCode = 42,
                androidRelease = "15",
                sdk = 35,
                permissions = DiagnosticPermissions(
                    writeSettings = true,
                    usageAccess = true,
                    overlay = false,
                    notificationAccess = true,
                ),
            ),
            report = { "" },
            onReconnect = {},
        )
    }
}
