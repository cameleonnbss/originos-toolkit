package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import dev.cameleonnbss.originostoolkit.core.JournalEntry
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
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The long-press action menu on a tweak survives a recreation. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class TweaksMenuRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val tweak = Tweak(
        id = "fixture",
        name = "Fixture menu",
        category = "display",
        summary = "Un réglage de test.",
        details = "Détails du réglage.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    @Test
    fun theActionMenuStaysOpenAfterARecreation() {
        val state = ToolkitUiState(
            catalog = Catalog(
                version = 1,
                updatedAt = "",
                categories = listOf(Category("display", "Affichage", "", "")),
                tweaks = listOf(tweak),
                profiles = emptyList(),
                awesome = emptyList(),
            ),
            shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
            writeSettingsGranted = true,
            journal = listOf(
                JournalEntry(tweak.id, tweak.name, "2026-12-19T12:00:00", emptyList()),
            ),
        )
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                TweaksScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                    onOpenTweakHelp = {},
                )
            }
        }

        compose.onNodeWithTag("tweak.header.fixture").performTouchInput { longClick() }
        compose.onNodeWithTag("tweak.menu.fixture").assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("tweak.menu.fixture").assertExists()
    }
}
