package dev.cameleonnbss.originostoolkit

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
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
 * The access screens at the worst layout: 320 dp wide, 2x font, light and dark.
 *
 * The old bug was text that left its row or grew under the next one when the
 * font was enlarged. The capability header, the disabled cards and the help page
 * are new, so they get the same treatment as every other screen: if a badge, a
 * button or a sentence does not fit, this render shows it.
 */
class NoShizukuLargeFontPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            screenHeight = 2400,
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

    private fun snapshot(
        name: String,
        mode: ThemeMode,
        content: @Composable () -> Unit,
    ) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(ThemeStyle.ORIGIN, mode) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    content()
                }
            }
        }
    }

    @Test
    fun settingsLight() = settings(ThemeMode.LIGHT, "access-settings-320-2x")

    @Test
    fun settingsDark() = settings(ThemeMode.DARK, "access-settings-dark-320-2x")

    private fun settings(mode: ThemeMode, name: String) {
        val viewModel = mock(ToolkitViewModel::class.java)
        val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle: Lifecycle =
                LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        }
        val backOwner = object : OnBackPressedDispatcherOwner {
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
            override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        }
        snapshot(name, mode) {
            CompositionLocalProvider(
                LocalOnBackPressedDispatcherOwner provides backOwner,
                LocalLifecycleOwner provides lifecycleOwner,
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

    @Test
    fun tweaksLight() = tweaks(ThemeMode.LIGHT, "access-tweaks-320-2x")

    @Test
    fun tweaksDark() = tweaks(ThemeMode.DARK, "access-tweaks-dark-320-2x")

    private fun tweaks(mode: ThemeMode, name: String) {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot(name, mode) {
            TweaksScreen(
                state = state(),
                viewModel = viewModel,
                onOpenHelp = {},
                initialCategory = "debloat",
            )
        }
    }

    @Test
    fun debloatLight() = debloat(ThemeMode.LIGHT, "access-debloat-320-2x")

    @Test
    fun debloatDark() = debloat(ThemeMode.DARK, "access-debloat-dark-320-2x")

    private fun debloat(mode: ThemeMode, name: String) {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot(name, mode) {
            DebloatScreen(state = state(), viewModel = viewModel, onOpenHelp = {})
        }
    }

    @Test
    fun helpLight() = help(ThemeMode.LIGHT, "access-help-320-2x")

    @Test
    fun helpDark() = help(ThemeMode.DARK, "access-help-dark-320-2x")

    private fun help(mode: ThemeMode, name: String) {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot(name, mode) {
            HelpScreen(
                state = state(),
                viewModel = viewModel,
                onOpenUrl = {},
                onBack = {},
            )
        }
    }
}
