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
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class DashboardUndoPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 2200,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun lastChangeHasOneTapUndo() {
        val container = AppContainer(paparazzi.context)
        val state = ToolkitUiState(
            catalog = container.catalog,
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
            journal = listOf(
                JournalEntry(
                    tweakId = "force-max-refresh-rate",
                    name = "Force maximum refresh rate",
                    appliedAt = "2026-12-13T02:00:00Z",
                    inverse = listOf(
                        Action("settings_put", mapOf("ns" to "system", "key" to "peak_refresh_rate", "value" to "60.0")),
                    ),
                ),
            ),
            packagesLoaded = true,
        )
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "undo-last-change") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    DashboardScreen(
                        state = state,
                        viewModel = viewModel,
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
