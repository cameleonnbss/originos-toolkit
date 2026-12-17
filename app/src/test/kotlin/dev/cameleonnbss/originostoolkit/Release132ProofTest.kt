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
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.AwesomeEntry
import dev.cameleonnbss.originostoolkit.core.model.AwesomeSection
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleClearDialog
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The 1.32.0 captures: an accent-less search finding an accented Discover tool,
 * and the confirmation before clearing the console transcript in the three
 * looks.
 */
class Release132ProofTest {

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

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = emptyList(),
        tweaks = emptyList(),
        profiles = emptyList(),
        awesome = listOf(
            AwesomeSection(
                id = "display",
                name = "Affichage",
                blurb = "Fréquence, écran et veille",
                entries = listOf(
                    AwesomeEntry(
                        name = "Écran adaptatif",
                        repo = "example/adaptive-screen",
                        url = "https://github.com/example/adaptive-screen",
                        access = "no-root",
                        description = "Ajuste la fréquence de l'écran sans root.",
                        tags = emptyList(),
                    ),
                    AwesomeEntry(
                        name = "Réglages système",
                        repo = "example/system-settings",
                        url = "https://github.com/example/system-settings",
                        access = "no-root",
                        description = "Ouvre les options d'affichage avancées.",
                        tags = emptyList(),
                    ),
                ),
            ),
            AwesomeSection(
                id = "shizuku",
                name = "Écosystème Shizuku",
                blurb = "Outils pilotés par l'assistant shell",
                entries = listOf(
                    AwesomeEntry(
                        name = "Shizuku",
                        repo = "RikkaApps/Shizuku",
                        url = "https://github.com/RikkaApps/Shizuku",
                        access = "shizuku",
                        description = "Expose l'API shell aux applications autorisées.",
                        tags = emptyList(),
                    ),
                ),
            ),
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
    fun discoverAccentSearchOriginLight() {
        capture("discover-accents-fr-origin-light", "origin", ThemeMode.LIGHT) {
            AwesomeScreen(
                state = ToolkitUiState(catalog = catalog),
                viewModel = mock(ToolkitViewModel::class.java),
                onOpenUrl = {},
                initialQuery = "ecran",
            )
        }
    }

    private fun consoleClear(style: String, mode: ThemeMode) {
        capture(
            "console-clear-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}",
            style,
            mode,
        ) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                ConsoleClearDialog(count = 2, onConfirm = {}, onDismiss = {})
            }
        }
    }

    @Test fun consoleClearOriginLight() = consoleClear("origin", ThemeMode.LIGHT)
    @Test fun consoleClearExpressiveLight() = consoleClear("expressive", ThemeMode.LIGHT)
    @Test fun consoleClearGlassDark() = consoleClear("glass", ThemeMode.DARK)
}
