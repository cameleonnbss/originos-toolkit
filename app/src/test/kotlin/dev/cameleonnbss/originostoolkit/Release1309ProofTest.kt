package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShowMoreButton
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The 1.30.9 captures: the helper failure on Home, the paged installed list in
 * Debloat and the paged app picker in Refresh.
 */
class Release1309ProofTest {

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
        categories = listOf(Category("display", "Affichage", "", "")),
        tweaks = emptyList<Tweak>(),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val packages = (0 until 85).map { "com.example.app" + it.toString().padStart(3, '0') }
    private val labels = packages.associateWith { pkg -> "Appli " + pkg.takeLast(3) }

    private val apps = (0 until 70).map { index ->
        val id = index.toString().padStart(3, '0')
        AppEntry("com.example.app$id", "Appli $id")
    }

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

    private val ready = ShizukuState(binderAlive = true, permissionGranted = true)

    private fun themeOf(name: String) = when (name) {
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
            ToolkitTheme(themeOf(style), mode) {
                AuraBackground(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    private fun homeHelper(style: String, mode: ThemeMode) {
        capture(
            name = "home-helper-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}",
            style = style,
            mode = mode,
        ) {
            DashboardScreen(
                state = ToolkitUiState(
                    catalog = catalog,
                    snapshot = phone,
                    shizuku = ready,
                    writeSettingsGranted = true,
                    helperError = "Shizuku's shell helper did not answer within 8 s.",
                ),
                viewModel = mock(ToolkitViewModel::class.java),
                onNavigate = {},
                onOpenUrl = {},
                onRequestOverlayAccess = {},
                onRequestUsageAccess = {},
                onOpenHelp = {},
            )
        }
    }

    private fun debloatInstalled(style: String, mode: ThemeMode) {
        capture(
            name = "debloat-installed-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}",
            style = style,
            mode = mode,
        ) {
            DebloatScreen(
                state = ToolkitUiState(
                    catalog = catalog,
                    shizuku = ready,
                    writeSettingsGranted = true,
                    installed = packages.toSet(),
                    disabled = setOf("com.example.app004"),
                    packageLabels = labels,
                    packagesLoaded = true,
                    packagesViaShell = true,
                ),
                viewModel = mock(ToolkitViewModel::class.java),
                onOpenHelp = {},
                initialMode = "installed",
            )
        }
    }

    private fun refreshApps(style: String, mode: ThemeMode) {
        capture(
            name = "refresh-apps-fr-$style-${if (mode == ThemeMode.DARK) "dark" else "light"}",
            style = style,
            mode = mode,
        ) {
            RefreshScreen(
                state = ToolkitUiState(
                    catalog = catalog,
                    shizuku = ready,
                    writeSettingsGranted = true,
                    apps = apps,
                    perAppRates = mapOf(
                        "com.example.app002" to 144,
                        "com.example.app005" to 60,
                    ),
                    supportedRates = listOf(60f, 120f, 144f),
                    defaultRefreshRate = 120,
                    currentRefreshRate = 120f,
                ),
                viewModel = mock(ToolkitViewModel::class.java),
                onRequestUsageAccess = {},
                onOpenHelp = {},
            )
        }
    }

    @Test fun homeHelperOriginLight() = homeHelper("origin", ThemeMode.LIGHT)
    @Test fun homeHelperExpressiveLight() = homeHelper("expressive", ThemeMode.LIGHT)
    @Test fun homeHelperGlassDark() = homeHelper("glass", ThemeMode.DARK)

    @Test fun debloatInstalledOriginLight() = debloatInstalled("origin", ThemeMode.LIGHT)
    @Test fun debloatInstalledGlassDark() = debloatInstalled("glass", ThemeMode.DARK)

    @Test fun refreshAppsOriginLight() = refreshApps("origin", ThemeMode.LIGHT)
    @Test fun refreshAppsGlassDark() = refreshApps("glass", ThemeMode.DARK)

    /** The bottom of the installed section: real rows, the caption and Show more. */
    @Test
    fun debloatPagingDetail() {
        capture("debloat-paging-fr-origin-light", "origin", ThemeMode.LIGHT) {
            Column(Modifier.padding(16.dp)) {
                SectionGroup(
                    title = stringResource(R.string.debloat_section_installed),
                    caption = stringResource(R.string.debloat_showing_count, 80, 85),
                ) {
                    val sample = listOf(
                        "com.example.app000" to R.string.debloat_state_enabled,
                        "com.example.app001" to R.string.debloat_state_enabled,
                        "com.example.app002" to R.string.debloat_state_disabled,
                    )
                    sample.forEach { (pkg, badge) ->
                        GroupRow(
                            title = labels[pkg].orEmpty(),
                            description = pkg,
                            divider = true,
                            trailing = { Text(stringResource(badge)) },
                        )
                    }
                    ShowMoreButton(step = 5, onClick = {})
                }
            }
        }
    }
}
