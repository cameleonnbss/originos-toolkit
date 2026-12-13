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
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class TweaksSearchPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 1600,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun state() = ToolkitUiState(
        catalog = AppContainer(paparazzi.context).catalog,
        shizuku = ShizukuState(),
    )

    @Test
    fun filteredResults() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "search-results") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = state(),
                        viewModel = viewModel,
                        onOpenHelp = {},
                        initialQuery = "refresh",
                    )
                }
            }
        }
    }

    @Test
    fun irreversibleTweakSaysThereIsNoUndo() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "search-no-undo") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = state(),
                        viewModel = viewModel,
                        onOpenHelp = {},
                        initialQuery = "trim caches",
                    )
                }
            }
        }
    }

    @Test
    fun emptyState() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "search-empty") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = state(),
                        viewModel = viewModel,
                        onOpenHelp = {},
                        initialQuery = "zzzz-not-a-tweak",
                    )
                }
            }
        }
    }
}
