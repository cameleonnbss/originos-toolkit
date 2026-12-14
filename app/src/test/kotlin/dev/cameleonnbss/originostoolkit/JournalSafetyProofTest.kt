package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The 1.27 safety-net header at the top of the real Journal. The before image
 * is the 1.26 journal, kept in `docs/screenshots/history/`.
 */
class JournalSafetyProofTest {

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
                undoActions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "1"))),
                redoActions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "0"))),
            ),
            Modification(
                id = "1",
                tweakId = "show-touches",
                tweakName = "Afficher les appuis",
                kind = ModificationKind.APPLY,
                at = "2026-12-13T20:41:03",
                oldValue = "0",
                newValue = "1",
                undoActions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "0"))),
                redoActions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "1"))),
            ),
        ),
        snapshots = listOf(
            ConfigSnapshot(
                id = "s3",
                at = "2026-12-14T21:41:00",
                label = "Avant « Afficher les appuis »",
                entries = listOf(
                    ConfigSnapshot.Entry("show-touches", "Afficher les appuis"),
                ),
            ),
            ConfigSnapshot(
                id = "s2",
                at = "2026-12-14T21:38:00",
                label = "Avant « Afficher les appuis »",
                entries = emptyList(),
            ),
            ConfigSnapshot(
                id = "s1",
                at = "2026-12-14T21:30:00",
                label = "Avant « Fréquence 120 Hz »",
                entries = emptyList(),
            ),
        ),
    )

    @Test
    fun safetyNetInTheThreeLooks() {
        val viewModel = mock(ToolkitViewModel::class.java)
        ThemeStyle.values().forEach { style ->
            paparazzi.snapshot(name = "journal-safety-fr-${style.id}") {
                ToolkitTheme(style, ThemeMode.LIGHT) {
                    AuraBackground(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            JournalScreen(state = state(), viewModel = viewModel, onOpenTweaks = {})
                        }
                    }
                }
            }
        }
    }
}
