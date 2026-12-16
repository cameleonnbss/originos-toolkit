package dev.cameleonnbss.originostoolkit

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * The six settings panes that had no capture before 1.30.4, in French and in
 * every look, with the scrollable page mounted on a phone-sized canvas.
 */
class SettingsPanesPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 2000,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val state by lazy {
        val container = AppContainer(paparazzi.context)
        ToolkitUiState(catalog = container.catalog, packagesLoaded = true)
    }

    @Test
    fun allSettingsPanesInEveryLook() {
        val panes = listOf(
            "APPEARANCE" to "appearance",
            "ACCESS" to "access",
            "BEHAVIOUR" to "behaviour",
            "LANGUAGE" to "language",
            "TOOLS" to "tools",
            "MAINTENANCE" to "maintenance",
        )
        ThemeStyle.values().forEach { style ->
            panes.forEach { (pane, slug) ->
                paparazzi.snapshot(name = "settings-$slug-${style.id}") {
                    val prefs = mock(Prefs::class.java) { invocation ->
                        when (invocation.method.returnType) {
                            String::class.java -> ""
                            Boolean::class.javaPrimitiveType -> false
                            Int::class.javaPrimitiveType -> 0
                            Long::class.javaPrimitiveType -> 0L
                            else -> null
                        }
                    }
                    `when`(prefs.themeStyle).thenReturn(style.id)
                    `when`(prefs.themeMode).thenReturn(ThemeMode.LIGHT.id)
                    `when`(prefs.iconStyle).thenReturn("gauge")
                    `when`(prefs.darkScheduleStart).thenReturn(21 * 60)
                    `when`(prefs.darkScheduleEnd).thenReturn(7 * 60)
                    `when`(prefs.darkScheduleEnabled).thenReturn(true)
                    val lifecycleOwner = object : LifecycleOwner {
                        override val lifecycle: Lifecycle =
                            LifecycleRegistry.createUnsafe(this).apply {
                                currentState = Lifecycle.State.RESUMED
                            }
                    }
                    val backOwner = object : OnBackPressedDispatcherOwner {
                        override val onBackPressedDispatcher = OnBackPressedDispatcher()
                        override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
                    }
                    val resultOwner = object : ActivityResultRegistryOwner {
                        override val activityResultRegistry = object : ActivityResultRegistry() {
                            override fun <I, O> onLaunch(
                                requestCode: Int,
                                contract: ActivityResultContract<I, O>,
                                input: I,
                                options: ActivityOptionsCompat?,
                            ) = Unit
                        }
                    }
                    CompositionLocalProvider(
                        LocalOnBackPressedDispatcherOwner provides backOwner,
                        LocalActivityResultRegistryOwner provides resultOwner,
                        LocalLifecycleOwner provides lifecycleOwner,
                    ) {
                        ToolkitTheme(style, ThemeMode.LIGHT) {
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                SettingsScreen(
                                    state = state,
                                    viewModel = mock(ToolkitViewModel::class.java),
                                    prefs = prefs,
                                    onOpenUrl = {},
                                    onNavigate = {},
                                    onRequestOverlayAccess = {},
                                    onRequestUsageAccess = {},
                                    permissions = PermissionsState(overlay = false, usage = false),
                                    initialPane = pane,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
