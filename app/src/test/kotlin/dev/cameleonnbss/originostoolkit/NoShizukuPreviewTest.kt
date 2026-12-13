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
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.HelpScreen
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * Proof renders for the no-Shizuku state.
 *
 * These are the screens a person sees before setting anything up: the header
 * says what is missing, the cards say why they are disabled, and the help page
 * says what to do. Paparazzi draws the real composables with a real catalog.
 */
class NoShizukuPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 1300,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun state(): ToolkitUiState {
        val container = AppContainer(paparazzi.context)
        return ToolkitUiState(
            catalog = container.catalog,
            snapshot = DeviceSnapshot(
                model = "V2547A",
                brand = "vivo",
                manufacturer = "vivo",
                androidRelease = "15",
                sdk = 35,
                originOsVersion = "6.0",
                density = 460,
                resolution = "1260x2800",
                peakRefreshRate = "144.0",
            ),
            shizuku = ShizukuState(),
            rootAvailable = false,
            packagesLoaded = true,
        )
    }

    @Test
    fun settingsCapabilities() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle: Lifecycle =
                LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        }
        val backOwner = object : OnBackPressedDispatcherOwner {
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
            override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        }
        paparazzi.snapshot(name = "access-settings") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalOnBackPressedDispatcherOwner provides backOwner,
                    LocalLifecycleOwner provides lifecycleOwner,
                ) {
                    Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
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
    fun tweaksDisabled() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "access-tweaks-disabled") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = state(),
                        viewModel = viewModel,
                        onOpenHelp = {},
                        initialCategory = "debloat",
                    )
                }
            }
        }
    }

    @Test
    fun debloatDisabled() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "access-debloat-disabled") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    DebloatScreen(state = state(), viewModel = viewModel, onOpenHelp = {})
                }
            }
        }
    }

    @Test
    fun helpPage() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "access-help") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    HelpScreen(
                        state = state(),
                        viewModel = viewModel,
                        onOpenUrl = {},
                        onBack = {},
                    )
                }
            }
        }
    }
}
