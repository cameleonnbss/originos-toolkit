package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The dark-schedule draft in Settings → Appearance survives a recreation. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class DarkScheduleRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle: Lifecycle =
            LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }
    private val backOwner = object : OnBackPressedDispatcherOwner {
        override val onBackPressedDispatcher = OnBackPressedDispatcher()
        override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
    }
    private val resultOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?,
            ) = Unit
        }
    }

    private fun mount(restoration: StateRestorationTester, prefs: Prefs) {
        val state = ToolkitUiState(
            catalog = AppContainer(context).catalog,
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        )
        restoration.setContent {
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
    }

    @Test
    fun typedTimesSurviveARecreationUntilApply() {
        val prefs = Prefs(context).apply {
            darkScheduleEnabled = true
            darkScheduleStart = 23 * 60
            darkScheduleEnd = 7 * 60
        }
        val restoration = StateRestorationTester(compose)
        mount(restoration, prefs)

        compose.onNodeWithTag("prefs.dark.start").performScrollTo().performTextReplacement("21:30")
        compose.onNodeWithTag("prefs.dark.end").performScrollTo().performTextReplacement("06:15")

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("prefs.dark.start").performScrollTo().assertTextContains("21:30")
        compose.onNodeWithTag("prefs.dark.end").performScrollTo().assertTextContains("06:15")
        assertEquals("the draft must not be saved before Apply", 23 * 60, prefs.darkScheduleStart)

        compose.onNodeWithTag("prefs.dark.apply").performScrollTo().performClick()
        assertEquals(21 * 60 + 30, prefs.darkScheduleStart)
        assertEquals(6 * 60 + 15, prefs.darkScheduleEnd)
    }

    @Test
    fun anInvalidTimeAndItsErrorSurviveARecreation() {
        val prefs = Prefs(context).apply {
            darkScheduleEnabled = true
            darkScheduleStart = 23 * 60
            darkScheduleEnd = 7 * 60
        }
        val restoration = StateRestorationTester(compose)
        mount(restoration, prefs)

        compose.onNodeWithTag("prefs.dark.start").performScrollTo().performTextReplacement("99:99")
        compose.onNodeWithTag("prefs.dark.apply").performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.prefs_dark_invalid)).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("prefs.dark.start").performScrollTo().assertTextContains("99:99")
        compose.onNodeWithText(context.getString(R.string.prefs_dark_invalid)).assertExists()
        assertEquals(23 * 60, prefs.darkScheduleStart)
    }
}
