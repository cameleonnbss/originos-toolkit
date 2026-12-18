package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Danger
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.ui.components.DangerConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.DangerProfileDialog
import dev.cameleonnbss.originostoolkit.ui.components.SectionCard
import dev.cameleonnbss.originostoolkit.ui.screens.AppPickerChips
import dev.cameleonnbss.originostoolkit.ui.screens.AppRow
import dev.cameleonnbss.originostoolkit.ui.screens.SnapshotDialog
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

/**
 * The 1.33.0 captures: the Island `template ›` label, the tweak danger
 * confirmation, the risky-profile warning and the journal restore picker.
 */
class Release133ProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 2400,
            xdpi = 160,
            ydpi = 160,
            density = AndroidDensity(160),
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val riskyTweak = Tweak(
        id = "density-compact",
        name = "Densité compacte",
        category = "display",
        summary = "Réduit la densité de l'écran pour afficher plus de contenu.",
        details = "Une densité plus basse rend les textes plus petits.",
        risk = Risk.HIGH,
        requires = Requirement.SHIZUKU,
        verified = true,
        declaredOneShot = false,
        originOs = listOf("originos5", "originos6"),
        actions = listOf(Action("wm_density_delta", mapOf("delta" to "-40"))),
        revert = emptyList(),
        verify = emptyList(),
        danger = Danger(
            warning = "Un texte trop petit peut rendre l'écran difficile à lire.",
            recovery = "Remettez la densité par défaut dans les réglages d'affichage.",
        ),
    )

    private fun style(name: String): ThemeStyle = when (name) {
        "expressive" -> ThemeStyle.EXPRESSIVE
        "glass" -> ThemeStyle.GLASS
        else -> ThemeStyle.ORIGIN
    }

    private fun capture(
        name: String,
        style: String,
        mode: ThemeMode,
        content: @Composable () -> Unit,
    ) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(style(style), mode) {
                AuraBackground(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    @Test
    fun islandTemplateLabelOriginLight() {
        capture("island-template-fr-origin-light", "origin", ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                SectionCard(title = "Recast") {
                    AppPickerChips(
                        picked = listOf("com.spotify.music"),
                        onPick = {},
                        onTemplateRequest = {},
                        installedApps = listOf(
                            AppRow("com.spotify.music", "Spotify"),
                            AppRow("com.waze", "Waze"),
                        ),
                        iconFor = { null },
                        labelFor = { it },
                        filter = null,
                    )
                }
            }
        }
    }

    @Test
    fun tweakDangerOriginLight() {
        capture("tweak-danger-fr-origin-light", "origin", ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                DangerConfirmDialog(tweak = riskyTweak, onConfirm = {}, onDismiss = {})
            }
        }
    }

    @Test
    fun profileDangerExpressiveLight() {
        capture("profile-danger-fr-expressive-light", "expressive", ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                DangerProfileDialog(
                    profileName = "Confidentialité renforcée",
                    tweaks = listOf(riskyTweak),
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun journalRestoreGlassDark() {
        capture("journal-restore-fr-glass-dark", "glass", ThemeMode.DARK) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                SnapshotDialog(
                    snapshots = listOf(
                        ConfigSnapshot(
                            id = "snap-1",
                            at = "2026-12-18T21:30:00",
                            label = "Avant essai",
                            entries = listOf(
                                ConfigSnapshot.Entry("clock-24-hour", "Horloge sur 24 heures"),
                                ConfigSnapshot.Entry("force-max-refresh-rate", "Fréquence maximale"),
                            ),
                        ),
                    ),
                    onDismiss = {},
                    onRestore = {},
                )
            }
        }
    }
}
