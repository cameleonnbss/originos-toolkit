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
import dev.cameleonnbss.originostoolkit.ui.screens.ClearOverridesDialog
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The 1.31.0 captures: Discover search in both looks, its empty state, and the
 * confirmation before clearing every per-app refresh rate.
 */
class Release131ProofTest {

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
                    AwesomeEntry(
                        name = "aShell",
                        repo = "RikkaApps/Shizuku",
                        url = "https://github.com/RikkaApps/Shizuku",
                        access = "shizuku",
                        description = "Une console adb sur le téléphone.",
                        tags = emptyList(),
                    ),
                    AwesomeEntry(
                        name = "App Manager",
                        repo = "MuntashirAkon/AppManager",
                        url = "https://github.com/MuntashirAkon/AppManager",
                        access = "shizuku",
                        description = "Gère les applications avec ou sans root.",
                        tags = emptyList(),
                    ),
                ),
            ),
            AwesomeSection(
                id = "debloat",
                name = "Débloat et réseau",
                blurb = "Sans root",
                entries = listOf(
                    AwesomeEntry(
                        name = "Canta",
                        repo = "samolego/Canta",
                        url = "https://github.com/samolego/Canta",
                        access = "shizuku",
                        description = "Désinstalle les paquets système avec Shizuku.",
                        tags = emptyList(),
                    ),
                    AwesomeEntry(
                        name = "PCAPdroid",
                        repo = "emanuele-f/PCAPdroid",
                        url = "https://github.com/emanuele-f/PCAPdroid",
                        access = "no-root",
                        description = "Capture le trafic réseau sans root.",
                        tags = emptyList(),
                    ),
                    AwesomeEntry(
                        name = "Universal Android Debloater",
                        repo = "Universal-Debloater-Alliance/universal-android-debloater-next-generation",
                        url = "https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation",
                        access = "adb",
                        description = "Débloat les applications via ADB.",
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

    private fun discover(style: String, mode: ThemeMode, query: String) {
        capture(
            "discover-$query-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}",
            style,
            mode,
        ) {
            AwesomeScreen(
                state = ToolkitUiState(catalog = catalog),
                viewModel = mock(ToolkitViewModel::class.java),
                onOpenUrl = {},
                initialQuery = query,
            )
        }
    }

    @Test fun discoverSearchOriginLight() = discover("origin", ThemeMode.LIGHT, "shizuku")
    @Test fun discoverSearchGlassDark() = discover("glass", ThemeMode.DARK, "shizuku")
    @Test fun discoverEmptyExpressiveLight() = discover("expressive", ThemeMode.LIGHT, "introuvable")

    private fun clearConfirm(style: String, mode: ThemeMode) {
        capture(
            "refresh-clear-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}",
            style,
            mode,
        ) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                ClearOverridesDialog(count = 2, onConfirm = {}, onDismiss = {})
            }
        }
    }

    @Test fun refreshClearOriginLight() = clearConfirm("origin", ThemeMode.LIGHT)
    @Test fun refreshClearGlassDark() = clearConfirm("glass", ThemeMode.DARK)
}
