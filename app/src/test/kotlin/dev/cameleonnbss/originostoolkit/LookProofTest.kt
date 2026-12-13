package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.screens.QuickPanel
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

/**
 * One focused before/after surface: the Liquid Glass quick panel.
 *
 * Keeping this to the four tiles means the screenshot changes only when the
 * tile material changes, not when another card is added to the dashboard.
 */
class LookProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 460,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun proof(name: String, mode: ThemeMode) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(ThemeStyle.GLASS, mode) {
                AuraBackground(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().padding(16.dp)) {
                        QuickPanel(onNavigate = {})
                    }
                }
            }
        }
    }

    @Test
    fun glassQuickPanelLight() = proof("quick-panel-glass-light", ThemeMode.LIGHT)

    @Test
    fun glassQuickPanelDark() = proof("quick-panel-glass-dark", ThemeMode.DARK)
}
