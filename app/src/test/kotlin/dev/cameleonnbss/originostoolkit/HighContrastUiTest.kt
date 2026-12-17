package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.provider.Settings
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Appearance
import dev.cameleonnbss.originostoolkit.core.Motion
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.LocalGlassDrift
import dev.cameleonnbss.originostoolkit.ui.theme.LocalHighContrast
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The high-contrast switch: it is saved, it reaches the theme, and the panel
 * look drops glass, shadow and the aura in favour of a 2 dp border.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class HighContrastUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun theSwitchIsSavedAndReadBackByTheAppearance() {
        val prefs = Prefs(context)
        prefs.highContrast = true
        assertEquals(true, Prefs(context).highContrast)
        assertEquals(true, Appearance.read(prefs, nowMinutes = 12 * 60).highContrast)
        prefs.highContrast = false
        assertEquals(false, Appearance.read(prefs, nowMinutes = 12 * 60).highContrast)
    }

    @Test
    fun tappingTheSwitchOnSettingsAppearanceTurnsHighContrastOn() {
        val prefs = Prefs(context)
        prefs.highContrast = false
        val state = ToolkitUiState(
            catalog = AppContainer(context).catalog,
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        )

        val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle: Lifecycle =
                LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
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
        compose.setContent {
            CompositionLocalProvider(
                LocalOnBackPressedDispatcherOwner provides backOwner,
                LocalActivityResultRegistryOwner provides resultOwner,
                LocalLifecycleOwner provides lifecycleOwner,
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    SettingsScreen(
                        state = state,
                        viewModel = mock(ToolkitViewModel::class.java),
                        prefs = prefs,
                        onOpenUrl = {},
                        onNavigate = {},
                        onRequestOverlayAccess = {},
                        onRequestUsageAccess = {},
                        permissions = PermissionsState(false, false),
                        initialPane = "APPEARANCE",
                    )
                }
            }
        }

        compose.onNodeWithTag("prefs.high_contrast").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(true, prefs.highContrast)
    }

    @Test
    fun theThemeProvidesHighContrastPanelLookAndNoGlassDriftAnimation() {
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Settings.Global.putFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, 0f)
        Settings.Global.putFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 0f)
        assertTrue("test needs reduced motion", Motion.isReduced(context))

        var seenHighContrast = false
        var seenDrift = -1f
        var borderDp = -1f
        var sheen = true
        compose.setContent {
            ToolkitTheme(ThemeStyle.GLASS, ThemeMode.DARK, highContrast = true) {
                seenHighContrast = LocalHighContrast.current
                seenDrift = LocalGlassDrift.current.position.value
                val look = panelLook(elevated = true)
                borderDp = look.borderWidth.value
                sheen = look.sheen
            }
        }
        compose.waitForIdle()
        assertTrue(seenHighContrast)
        assertEquals(0.5f, seenDrift)
        assertEquals(2f, borderDp, 0.01f)
        assertFalse("high contrast never uses the glass pane", sheen)
        assertEquals(2.dp.value, borderDp, 0.01f)
    }
}
