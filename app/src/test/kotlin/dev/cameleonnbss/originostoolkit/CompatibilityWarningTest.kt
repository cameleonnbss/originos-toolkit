package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyBoolean
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The warning is a real gate on the wrong phone, and only on the wrong phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class CompatibilityWarningTest {

    @get:Rule
    val compose = createComposeRule()

    private val tweak = Tweak(
        id = "fixture",
        name = "Fixture compatibilité",
        category = "display",
        summary = "Un réglage de test.",
        details = "Détails.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = listOf("originos4", "originos5"),
        actions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val vivo = DeviceSnapshot(
        manufacturer = "vivo",
        brand = "vivo",
        model = "V29",
        fingerprint = "vivo/V29",
        androidRelease = "14",
        sdk = 34,
        originOsVersion = "5.0.10",
    )

    private val pixel = DeviceSnapshot(
        manufacturer = "Google",
        brand = "google",
        model = "Pixel 8",
        fingerprint = "google/shiba",
        androidRelease = "15",
        sdk = 35,
    )

    private fun show(snapshot: DeviceSnapshot, viewModel: ToolkitViewModel) {
        val state = ToolkitUiState(
            catalog = Catalog(
                version = 1,
                updatedAt = "",
                categories = listOf(Category("display", "Affichage", "", "")),
                tweaks = listOf(tweak),
                profiles = emptyList(),
                awesome = emptyList(),
            ),
            snapshot = snapshot,
            shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
            writeSettingsGranted = true,
        )
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }
    }

    private fun askToApply() {
        compose.onNodeWithTag("tweak.header.fixture").performClick()
        compose.onNodeWithTag("tweak.apply.fixture").performClick()
    }

    @Test
    fun theWrongPhoneShowsTheWarningAndCancelAppliesNothing() {
        val viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java)
        show(pixel, viewModel)

        compose.onNodeWithText("Non pris en charge").assertExists()
        askToApply()
        compose.onNodeWithTag("tweak.unsupported.dialog").assertExists()
        compose.onNodeWithTag("tweak.unsupported.cancel").performClick()
        compose.onNodeWithTag("tweak.unsupported.dialog").assertDoesNotExist()
        verify(viewModel, never()).applyTweak(any() ?: tweak, anyBoolean())
    }

    @Test
    fun applyAnywayReachesTheEngineAfterTheWarning() {
        val viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java)
        show(pixel, viewModel)

        askToApply()
        compose.onNodeWithTag("tweak.unsupported.confirm").performClick()
        compose.onNodeWithTag("tweak.unsupported.dialog").assertDoesNotExist()
        verify(viewModel).applyTweak(tweak, false)
    }

    @Test
    fun theRightPhoneHasNoWarning() {
        val viewModel: ToolkitViewModel = mock(ToolkitViewModel::class.java)
        show(vivo, viewModel)

        compose.onNodeWithText("Fonctionne").assertExists()
        askToApply()
        compose.onNodeWithTag("tweak.unsupported.dialog").assertDoesNotExist()
        verify(viewModel).applyTweak(tweak, false)
    }
}
