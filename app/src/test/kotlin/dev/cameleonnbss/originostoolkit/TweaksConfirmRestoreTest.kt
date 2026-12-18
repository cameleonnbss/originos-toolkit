package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Danger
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
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The danger and compatibility confirmations survive a recreation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class TweaksConfirmRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val action = Action(
        "settings_put",
        mapOf("ns" to "system", "key" to "time_12_24", "value" to "24"),
    )

    private val dangerTweak = Tweak(
        id = "fixture-danger",
        name = "Fixture risquée",
        category = "display",
        summary = "Un réglage risqué de test.",
        details = "Détails.",
        risk = Risk.HIGH,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(action),
        revert = emptyList(),
        verify = emptyList(),
        danger = Danger("Attention au réglage.", "Remettez la valeur précédente."),
    )

    private val unsupportedTweak = Tweak(
        id = "fixture-unsupported",
        name = "Fixture non prise en charge",
        category = "display",
        summary = "Un réglage hors Vivo.",
        details = "Détails.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(action),
        revert = emptyList(),
        verify = emptyList(),
    )

    private fun state(tweak: Tweak, snapshot: DeviceSnapshot? = null) = ToolkitUiState(
        catalog = Catalog(
            version = 1,
            updatedAt = "",
            categories = listOf(Category("display", "Affichage", "", "")),
            tweaks = listOf(tweak),
            profiles = emptyList(),
            awesome = emptyList(),
        ),
        shizuku = ShizukuState(),
        writeSettingsGranted = true,
        snapshot = snapshot,
    )

    private fun mount(
        restoration: StateRestorationTester,
        initialState: ToolkitUiState,
        viewModel: ToolkitViewModel,
    ) {
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = initialState,
                    viewModel = viewModel,
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }
    }

    @Test
    fun theDangerConfirmationStaysOpenAfterARecreation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val restoration = StateRestorationTester(compose)
        mount(restoration, state(dangerTweak), viewModel)

        compose.onNodeWithTag("tweak.header.${dangerTweak.id}").performScrollTo().performClick()
        compose.onNodeWithTag("tweak.apply.${dangerTweak.id}")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        compose.onNodeWithText(context.getString(R.string.danger_title)).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(context.getString(R.string.danger_title)).assertExists()
        compose.onNodeWithText(context.getString(R.string.danger_apply)).performClick()
        verify(viewModel).applyTweak(dangerTweak, false)
    }

    @Test
    fun theUnsupportedConfirmationStaysOpenAfterARecreation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val restoration = StateRestorationTester(compose)
        val snapshot = DeviceSnapshot(
            model = "Pixel 7",
            brand = "google",
            manufacturer = "Google",
            androidRelease = "14",
            sdk = 34,
        )
        mount(restoration, state(unsupportedTweak, snapshot), viewModel)

        compose.onNodeWithTag("tweak.header.${unsupportedTweak.id}")
            .performScrollTo()
            .performClick()
        compose.onNodeWithTag("tweak.apply.${unsupportedTweak.id}")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        compose.onNodeWithTag("tweak.unsupported.dialog").assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("tweak.unsupported.dialog").assertExists()
        compose.onNodeWithTag("tweak.unsupported.confirm").performClick()
        verify(viewModel).applyTweak(unsupportedTweak, false)
    }
}
