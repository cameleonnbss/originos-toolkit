package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.AboutFacts
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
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
import dev.cameleonnbss.originostoolkit.ui.screens.AboutPane
import dev.cameleonnbss.originostoolkit.ui.screens.DiagnosticScreen
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The 1.35.0 captures: the Diagnostic report button, the About copy blocks,
 * the Journal export row and the tweaks list whose action menu is kept.
 */
class Release135ProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 1800,
            xdpi = 160,
            ydpi = 160,
            density = AndroidDensity(160),
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val facts = AboutFacts(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        certificateSha256 = "DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:" +
            "94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D",
        apkSha256 = "421689b2de7f01b92aa0855c45858e6de1965376d2f32c0893e31316f7d28561",
    )

    private val tweak = Tweak(
        id = "show-touches",
        name = "Afficher les touches",
        category = "display",
        summary = "Affiche un point sous chaque doigt.",
        details = "Utile pour montrer un geste ou vérifier un écran tactile.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = listOf("originos4", "originos5"),
        actions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "1")),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = listOf(Category("display", "Affichage", "", "")),
        tweaks = listOf(tweak),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val history = listOf(
        Modification(
            "1",
            "show-touches",
            "Afficher les touches",
            ModificationKind.APPLY,
            "2026-12-19T10:41:03",
            "0",
            "1",
        ),
        Modification(
            "2",
            "clock-24-hour",
            "Horloge sur 24 heures",
            ModificationKind.REVERT,
            "2026-12-19T10:35:12",
            "24",
            "12",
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
    fun diagnosticCopyOriginLight() {
        capture("diagnostic-copy-fr-origin-light", "origin", ThemeMode.LIGHT) {
            DiagnosticScreen(
                status = DiagnosticStatus(
                    helper = ShizukuState(binderAlive = true, permissionGranted = true),
                    helperVersion = 13,
                    helperUid = 2000,
                    appVersion = BuildConfig.VERSION_NAME,
                    appVersionCode = BuildConfig.VERSION_CODE,
                    androidRelease = "15",
                    sdk = 35,
                    permissions = DiagnosticPermissions(writeSettings = true, usageAccess = true),
                ),
                report = { "OriginOS Toolkit diagnostic report" },
                onReconnect = {},
            )
        }
    }

    @Test
    fun aboutCopyExpressiveLight() {
        capture("about-copy-fr-expressive-light", "expressive", ThemeMode.LIGHT) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                AboutPane(
                    onOpenUrl = {},
                    onOpenFirstSteps = {},
                    facts = facts,
                    diagnosticReport = { "OriginOS Toolkit diagnostic report" },
                )
            }
        }
    }

    @Test
    fun journalExportGlassDark() {
        capture("journal-export-fr-glass-dark", "glass", ThemeMode.DARK) {
            JournalScreen(
                state = ToolkitUiState(
                    catalog = catalog,
                    shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                    writeSettingsGranted = true,
                    history = history,
                ),
                viewModel = mock(ToolkitViewModel::class.java),
                onOpenTweaks = {},
            )
        }
    }

    @Test
    fun tweaksListOriginLight() {
        capture("tweaks-list-fr-origin-light", "origin", ThemeMode.LIGHT) {
            TweaksScreen(
                state = ToolkitUiState(
                    catalog = catalog,
                    shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
                    writeSettingsGranted = true,
                    favorites = setOf(tweak.id),
                ),
                viewModel = mock(ToolkitViewModel::class.java),
                onOpenHelp = {},
                onOpenTweakHelp = {},
            )
        }
    }
}
