package dev.cameleonnbss.originostoolkit

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.FirstStepsProgress
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.AboutPane
import dev.cameleonnbss.originostoolkit.ui.screens.FirstStepsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.mockito.Mockito.mock
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class FirstStepsUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aCompletePageShowsThreeDoneStepsAndFinishes() {
        var closed = false
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                FirstStepsScreen(
                    progress = FirstStepsProgress(
                        helperReady = true,
                        permissionReady = true,
                        firstTweakApplied = true,
                    ),
                    onOpenHelp = {},
                    onRetryHelper = {},
                    onRequestSettings = {},
                    onOpenTweaks = {},
                    onClose = { closed = true },
                )
            }
        }

        compose.onNodeWithTag("firststeps.what").assertExists()
        compose.onNodeWithText("Ce que fait l’appli").assertExists()
        compose.onNodeWithText("Suivez les étapes depuis le haut", substring = true).assertExists()
        listOf("helper", "permission", "tweak").forEach { step ->
            compose.onNodeWithTag("firststeps.state.$step")
                .assertTextContains("Fait")
        }
        compose.onNodeWithText("3 sur 3 fait").assertExists()
        compose.onNodeWithTag("firststeps.finish").performClick()
        assertTrue(closed)
    }

    @Test
    fun aboutOpensThePageAgainAfterItWasClosed() {
        var opened = 0
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AboutPane(onOpenUrl = {}, onOpenFirstSteps = { opened++ })
                }
            }
        }

        compose.onNodeWithText("Premiers pas").performScrollTo().performClick()
        assertTrue(opened == 1)
    }

    @Test
    fun theFirstStepsPageExplainsWhatTheAppDoesAndHowToGrantTheRight() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                FirstStepsScreen(
                    progress = FirstStepsProgress(
                        helperReady = false,
                        permissionReady = false,
                        firstTweakApplied = false,
                    ),
                    onOpenHelp = {},
                    onRetryHelper = {},
                    onRequestSettings = {},
                    onOpenTweaks = {},
                    onClose = {},
                )
            }
        }
        compose.onNodeWithTag("firststeps.what").assertExists()
        compose.onNodeWithText("Ce que fait l’appli").assertExists()
        compose.onNodeWithText(
            "activez « Autoriser la modification des réglages système »",
            substring = true,
        ).assertExists()
    }

    @Test
    fun settingsOffersToReviewFirstSteps() {
        var opened = 0
        val context = androidx.test.core.app.ApplicationProvider
            .getApplicationContext<android.content.Context>()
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
                        state = ToolkitUiState(
                            catalog = AppContainer(context).catalog,
                            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                            writeSettingsGranted = true,
                            packagesLoaded = true,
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
                        ),
                        viewModel = mock(ToolkitViewModel::class.java),
                        prefs = Prefs(context),
                        onOpenUrl = {},
                        onNavigate = {},
                        onRequestOverlayAccess = {},
                        onRequestUsageAccess = {},
                        permissions = PermissionsState(overlay = false, usage = false),
                        onOpenFirstSteps = { opened++ },
                    )
                }
            }
        }
        compose.onNodeWithText("Revoir les premiers pas").performScrollTo().performClick()
        assertTrue(opened == 1)
    }
}
