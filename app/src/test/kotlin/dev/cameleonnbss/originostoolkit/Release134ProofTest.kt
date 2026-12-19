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
import dev.cameleonnbss.originostoolkit.core.ProfileSkip
import dev.cameleonnbss.originostoolkit.core.ProfileSkipReason
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileReportDialog
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

/**
 * The 1.34.0 captures: the profile export and import reports, the backup
 * restore confirmation and the emergency rollback confirmation.
 */
class Release134ProofTest {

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
    fun profileExportOriginLight() {
        capture("profiles-export-fr-origin-light", "origin", ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                ProfileReportDialog(
                    title = "Exporter « Équilibre »",
                    body = "4 réglage(s) seront écrits.",
                    included = listOf(
                        "Fréquence d'affichage adaptative",
                        "Afficher les touches",
                        "Horloge sur 24 heures",
                        "Échelle d'animation 0,5×",
                    ),
                    skipped = emptyList(),
                    note = "Le fichier garde tous les réglages. La liste bloquée dit seulement ce que ce téléphone ne peut pas exécuter maintenant.",
                    confirmLabel = "Choisir le fichier",
                    confirmEnabled = true,
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun profileImportExpressiveLight() {
        capture("profiles-import-fr-expressive-light", "expressive", ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                ProfileReportDialog(
                    title = "Importer « Équilibre »",
                    body = "3 réglage(s) peuvent s’exécuter sur ce téléphone.",
                    included = listOf(
                        "Fréquence d'affichage adaptative",
                        "Afficher les touches",
                        "Horloge sur 24 heures",
                    ),
                    skipped = listOf(
                        ProfileSkip(
                            id = "density-compact",
                            name = "Densité compacte",
                            reason = ProfileSkipReason.NEEDS_ACCESS,
                        ),
                    ),
                    note = null,
                    confirmLabel = "Appliquer (3)",
                    confirmEnabled = true,
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun backupRestoreConfirmGlassDark() {
        capture("backup-confirm-fr-glass-dark", "glass", ThemeMode.DARK) {
            ConfirmDialog(
                title = "Restaurer cette sauvegarde ?",
                body = "Les réglages du fichier remplacent les réglages actuels ; les fréquences par app et les lignes de journal sont ajoutées. Rien n'est supprimé.",
                confirmLabel = "Restaurer",
                onConfirm = {},
                onDismiss = {},
            )
        }
    }

    @Test
    fun emergencyConfirmOriginLight() {
        capture("emergency-confirm-fr-origin-light", "origin", ThemeMode.LIGHT) {
            ConfirmDialog(
                title = "Tout annuler ?",
                body = "Cette action restaure les métriques d’écran et annule 2 modification(s), de la plus récente à la plus ancienne. Un échec reste dans le journal.",
                confirmLabel = "Tout annuler maintenant",
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}
