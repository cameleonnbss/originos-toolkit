package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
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

/** The safety-net restore picker stays open across a recreation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class JournalRestoreDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val snapshot = ConfigSnapshot(
        id = "snap-1",
        at = "2026-12-18T10:00:00",
        label = "Avant essai",
        entries = listOf(ConfigSnapshot.Entry("fixture", "Fixture")),
    )

    @Test
    fun theRestorePickerStaysOpenAfterARecreation() {
        val viewModel = mock(ToolkitViewModel::class.java)
        val state = ToolkitUiState(
            catalog = Catalog(1, "", emptyList(), emptyList(), emptyList(), emptyList()),
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
            snapshots = listOf(snapshot),
        )
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                JournalScreen(state = state, viewModel = viewModel, onOpenTweaks = {})
            }
        }

        compose.onNodeWithTag("journal.safety.restore").performClick()
        val title = context.getString(R.string.journal_snapshot_title)
        compose.onNodeWithText(title).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(title).assertExists()
        compose.onNodeWithTag("journal.snapshot.${snapshot.id}").performClick()
        verify(viewModel).restoreSnapshot(snapshot)
    }
}
