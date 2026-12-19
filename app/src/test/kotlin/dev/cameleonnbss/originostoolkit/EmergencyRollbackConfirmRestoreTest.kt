package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.EmergencyRollbackScreen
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

/** The emergency rollback confirmation survives a recreation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class EmergencyRollbackConfirmRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val state = ToolkitUiState(
        catalog = Catalog(
            version = 1,
            updatedAt = "",
            categories = emptyList(),
            tweaks = emptyList(),
            profiles = emptyList(),
            awesome = emptyList(),
        ),
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        journal = listOf(
            JournalEntry(
                tweakId = "show-touches",
                name = "Afficher les touches",
                appliedAt = "2026-12-18T21:30:00",
                inverse = listOf(
                    Action(
                        "settings_put",
                        mapOf("ns" to "system", "key" to "show_touches", "value" to "0"),
                    ),
                ),
            ),
        ),
    )

    @Test
    fun thePanicResetConfirmationStaysOpenAfterARecreation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                EmergencyRollbackScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.emergency_action))
            .performScrollTo()
            .performClick()
        val title = context.getString(R.string.emergency_confirm_title)
        compose.onNodeWithText(title).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(title).assertExists()
        compose.onNode(
            hasText(context.getString(R.string.emergency_action)) and hasAnyAncestor(isDialog()),
        ).performClick()
        verify(viewModel).panicReset()
    }
}
