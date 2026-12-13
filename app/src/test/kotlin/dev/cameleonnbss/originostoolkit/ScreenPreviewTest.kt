package dev.cameleonnbss.originostoolkit

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.Suggestion
import dev.cameleonnbss.originostoolkit.core.SuggestionKind
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class ScreenPreviewTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            screenHeight = 1800,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 2f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun state(): ToolkitUiState {
        val container = AppContainer(paparazzi.context)
        return ToolkitUiState(
            catalog = container.catalog,
            suggestions = listOf(
                Suggestion("no-access", SuggestionKind.NO_ACCESS),
                Suggestion("headroom", SuggestionKind.REFRESH_HEADROOM),
            ),
            currentRefreshRate = 120f,
            supportedRates = listOf(60f, 120f, 144f),
            defaultRefreshRate = 144,
            frameLockHz = 144,
            packagesLoaded = true,
        )
    }

    @Test
    fun dashboardAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "dashboard-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFEDF0F4)),
                ) {
                    DashboardScreen(
                        state = state(),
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

    @Test
    fun refreshAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "refresh-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFEDF0F4)),
                ) {
                    RefreshScreen(
                        state = state(),
                        viewModel = viewModel,
                        onRequestUsageAccess = {},
                        onOpenHelp = {},
                    )
                }
            }
        }
    }

    @Test
    fun settingsAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle: Lifecycle =
                LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        }
        val backOwner = object : OnBackPressedDispatcherOwner {
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
            override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        }
        paparazzi.snapshot(name = "settings-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalOnBackPressedDispatcherOwner provides backOwner,
                    LocalLifecycleOwner provides lifecycleOwner,
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0xFFEDF0F4)),
                    ) {
                        SettingsScreen(
                            state = state(),
                            viewModel = viewModel,
                            prefs = Prefs(paparazzi.context),
                            onOpenUrl = {},
                            onNavigate = {},
                            onRequestOverlayAccess = {},
                            onRequestUsageAccess = {},
                            permissions = PermissionsState(overlay = false, usage = false),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun tweaksAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "tweaks-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(state = state(), viewModel = viewModel, onOpenHelp = {})
                }
            }
        }
    }

    @Test
    fun debloatAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "debloat-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    DebloatScreen(state = state(), viewModel = viewModel, onOpenHelp = {})
                }
            }
        }
    }

    @Test
    fun awesomeAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "awesome-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    AwesomeScreen(state = state(), viewModel = viewModel, onOpenUrl = {})
                }
            }
        }
    }

    @Test
    fun originIslandAtLargeFont() {
        paparazzi.snapshot(name = "origin-island-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFEDF0F4)),
                ) {
                    OriginIslandScreen()
                }
            }
        }
    }

    @Test
    fun consoleAtLargeFont() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "console-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFEDF0F4)),
                ) {
                    ConsoleScreen(
                        state = state(),
                        viewModel = viewModel,
                        onOpenUrl = {},
                        onOpenHelp = {},
                    )
                }
            }
        }
    }
}
