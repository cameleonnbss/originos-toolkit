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
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * Renders the app in both modes and in each look.
 *
 * The layout tests only rendered the light OriginOS look. A dark scheme, a
 * translucent pane and a tonal pane can each break a row that is fine in the
 * default light theme, so every screen is rendered twice here: once per mode at
 * the narrow width and the 2x font the overlap audit uses.
 */
class ThemeAuditPreviewTest {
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

    private fun snapshot(
        name: String,
        style: ThemeStyle,
        mode: ThemeMode,
        content: @Composable () -> Unit,
    ) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(style = style, mode = mode) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    content()
                }
            }
        }
    }

    /** The dashboard in each look and each mode: the fastest read on a whole look. */
    @Test
    fun eachLook() {
        ThemeStyle.values().forEach { style ->
            listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
                val viewModel = mock(ToolkitViewModel::class.java)
                snapshot("look-${style.id}-${mode.id}", style, mode) {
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
    fun dashboardDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot("dark-dashboard", ThemeStyle.ORIGIN, ThemeMode.DARK) {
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

    @Test
    fun refreshDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot("dark-refresh", ThemeStyle.ORIGIN, ThemeMode.DARK) {
            RefreshScreen(state = state(), viewModel = viewModel, onRequestUsageAccess = {}, onOpenHelp = {})
        }
    }

    @Test
    fun settingsDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle: Lifecycle =
                LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        }
        val backOwner = object : OnBackPressedDispatcherOwner {
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
            override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        }
        snapshot("dark-settings", ThemeStyle.ORIGIN, ThemeMode.DARK) {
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
    fun tweaksDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot("dark-tweaks", ThemeStyle.ORIGIN, ThemeMode.DARK) {
            TweaksScreen(state = state(), viewModel = viewModel, onOpenHelp = {})
        }
    }

    @Test
    fun debloatDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot("dark-debloat", ThemeStyle.ORIGIN, ThemeMode.DARK) {
            DebloatScreen(state = state(), viewModel = viewModel, onOpenHelp = {})
        }
    }

    @Test
    fun awesomeDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot("dark-awesome", ThemeStyle.ORIGIN, ThemeMode.DARK) {
            AwesomeScreen(state = state(), viewModel = viewModel, onOpenUrl = {})
        }
    }

    @Test
    fun originIslandDark() {
        snapshot("dark-origin-island", ThemeStyle.ORIGIN, ThemeMode.DARK) {
            OriginIslandScreen()
        }
    }

    @Test
    fun consoleDark() {
        val viewModel = mock(ToolkitViewModel::class.java)
        snapshot("dark-console", ThemeStyle.ORIGIN, ThemeMode.DARK) {
            ConsoleScreen(state = state(), viewModel = viewModel, onOpenUrl = {}, onOpenHelp = {})
        }
    }
}
