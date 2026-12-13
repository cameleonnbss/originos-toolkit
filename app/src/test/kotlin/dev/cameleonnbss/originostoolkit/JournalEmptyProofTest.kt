package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * French renders of the two new surfaces, light and dark, in all three looks.
 *
 * The layouts are the real screens. The history rows carry the same values the
 * engine writes; the empty page is the search-with-no-result state a user hits.
 */
class JournalEmptyProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 1000,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun actions() = listOf(
        Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "1")),
    )

    private fun state() = ToolkitUiState(
        catalog = AppContainer(paparazzi.context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        history = listOf(
            Modification(
                id = "2",
                tweakId = "show-touches",
                tweakName = "Afficher les appuis",
                kind = ModificationKind.UNDO,
                at = "2026-12-13T20:42:11",
                oldValue = "1",
                newValue = "0",
                undoActions = actions(),
                redoActions = actions(),
            ),
            Modification(
                id = "1",
                tweakId = "show-touches",
                tweakName = "Afficher les appuis",
                kind = ModificationKind.APPLY,
                at = "2026-12-13T20:41:03",
                oldValue = "0",
                newValue = "1",
                undoActions = actions(),
                redoActions = actions(),
            ),
        ),
    )

    @Test
    fun journalAndEmptyStateAcrossTheThreeLooks() {
        val viewModel = mock(ToolkitViewModel::class.java)
        ThemeStyle.values().forEach { style ->
            listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
                val suffix = "${style.id}-${mode.id}"
                paparazzi.snapshot(name = "journal-fr-$suffix") {
                    ToolkitTheme(style, mode) {
                        AuraBackground(Modifier.fillMaxSize()) {
                            JournalScreen(state = state(), viewModel = viewModel, onOpenTweaks = {})
                        }
                    }
                }
                paparazzi.snapshot(name = "empty-fr-$suffix") {
                    ToolkitTheme(style, mode) {
                        AuraBackground(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize()) {
                                TweaksScreen(
                                    state = state().copy(history = emptyList()),
                                    viewModel = viewModel,
                                    onOpenHelp = {},
                                    initialQuery = "introuvable",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
