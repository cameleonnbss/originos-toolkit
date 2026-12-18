package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Danger
import dev.cameleonnbss.originostoolkit.core.model.Profile
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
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

/** The profile danger warning on Home survives a recreation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class DashboardProfileConfirmRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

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
        actions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24")),
        ),
        revert = emptyList(),
        verify = emptyList(),
        danger = Danger("Attention au profil.", "Remettez la valeur précédente."),
    )

    private val profile = Profile(
        id = "fixture-profile",
        name = "Profil risqué",
        blurb = "Un profil de test.",
        icon = "balance",
        tweaks = listOf(dangerTweak.id),
    )

    @Test
    fun theProfileDangerWarningStaysOpenAfterARecreation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val state = ToolkitUiState(
            catalog = Catalog(
                version = 1,
                updatedAt = "",
                categories = listOf(Category("display", "Affichage", "", "")),
                tweaks = listOf(dangerTweak),
                profiles = listOf(profile),
                awesome = emptyList(),
            ),
            shizuku = ShizukuState(),
            writeSettingsGranted = true,
        )
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DashboardScreen(
                    state = state,
                    viewModel = viewModel,
                    onNavigate = {},
                    onOpenUrl = {},
                    onRequestOverlayAccess = {},
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.dash_apply))
            .performScrollTo()
            .performClick()
        val title = context.getString(R.string.danger_profile_title, profile.name)
        compose.onNodeWithText(title).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(title).assertExists()
        compose.onNodeWithText(context.getString(R.string.danger_apply)).performClick()
        verify(viewModel).applyIds(listOf(profile.id))
    }
}
