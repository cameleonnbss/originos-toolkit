package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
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
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The 1.30.8 captures: Home with the three live tiles in every look and mode,
 * plus high contrast on each look.
 */
class Release1308ProofTest {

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

    private fun tweak(id: String, name: String, summary: String) = Tweak(
        id = id,
        name = name,
        category = "display",
        summary = summary,
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = listOf("originos4", "originos5"),
        actions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to id, "value" to "1"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = listOf(Category("display", "Affichage", "", "")),
        tweaks = listOf(
            tweak("afficher-appuis", "Afficher les appuis", "Un point sous chaque doigt."),
            tweak("couleurs-vives", "Couleurs vives", "Sature l’écran et les icônes."),
        ),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val phone = DeviceSnapshot(
        manufacturer = "vivo",
        brand = "vivo",
        model = "V2547A",
        fingerprint = "vivo/V2547A",
        androidRelease = "15",
        sdk = 35,
        originOsVersion = "6.0.0",
        batteryPercent = 85,
        charging = false,
        storageFreeBytes = 51L * 1024 * 1024 * 1024,
        storageTotalBytes = 128L * 1024 * 1024 * 1024,
        ramFreeBytes = 4L * 1024 * 1024 * 1024,
        ramTotalBytes = 8L * 1024 * 1024 * 1024,
    )

    private val state = ToolkitUiState(
        catalog = catalog,
        snapshot = phone,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
    )

    private fun capture(
        name: String,
        style: ThemeStyle,
        mode: ThemeMode,
        highContrast: Boolean = false,
    ) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(style, mode, highContrast = highContrast) {
                AuraBackground(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        DashboardScreen(
                            state = state,
                            viewModel = mock(ToolkitViewModel::class.java),
                            onNavigate = {},
                            onOpenUrl = {},
                            onRequestOverlayAccess = {},
                            onRequestUsageAccess = {},
                            onOpenHelp = {},
                        )
                    }
                }
            }
        }
    }

    private fun normal(style: String, mode: ThemeMode) {
        val them = when (style) {
            "expressive" -> ThemeStyle.EXPRESSIVE
            "glass" -> ThemeStyle.GLASS
            else -> ThemeStyle.ORIGIN
        }
        capture("dashboard-live-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}", them, mode)
    }

    private fun contrast(style: String, mode: ThemeMode) {
        val them = when (style) {
            "expressive" -> ThemeStyle.EXPRESSIVE
            "glass" -> ThemeStyle.GLASS
            else -> ThemeStyle.ORIGIN
        }
        capture("contrast-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}", them, mode, highContrast = true)
    }

    @Test fun originLight() = normal("origin", ThemeMode.LIGHT)
    @Test fun originDark() = normal("origin", ThemeMode.DARK)
    @Test fun expressiveLight() = normal("expressive", ThemeMode.LIGHT)
    @Test fun expressiveDark() = normal("expressive", ThemeMode.DARK)
    @Test fun glassLight() = normal("glass", ThemeMode.LIGHT)
    @Test fun glassDark() = normal("glass", ThemeMode.DARK)

    @Test fun contrastOriginLight() = contrast("origin", ThemeMode.LIGHT)
    @Test fun contrastExpressiveLight() = contrast("expressive", ThemeMode.LIGHT)
    @Test fun contrastGlassLight() = contrast("glass", ThemeMode.LIGHT)
    @Test fun contrastGlassDark() = contrast("glass", ThemeMode.DARK)
}
