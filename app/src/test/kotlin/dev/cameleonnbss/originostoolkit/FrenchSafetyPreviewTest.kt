package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.components.DangerConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

/** The two safety screens in the language the user asked for, at 200 % font. */
class FrenchSafetyPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            screenHeight = 2200,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 2f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun state() = ToolkitUiState(
        catalog = AppContainer(paparazzi.context).catalog,
        shizuku = ShizukuState(),
    )

    @Test
    fun dangerInFrench() {
        paparazzi.snapshot(name = "danger-confirm-fr-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    DangerConfirmDialog(
                        tweak = requireNotNull(
                            AppContainer(paparazzi.context).catalog.tweak("density-compact"),
                        ),
                        onConfirm = {},
                        onDismiss = {},
                    )
                }
            }
        }
    }

    @Test
    fun shizukuStateInFrench() {
        paparazzi.snapshot(name = "shizuku-empty-fr-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    ShizukuEmptyState(
                        state = state(),
                        onRetry = {},
                        onOpenHelp = {},
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
