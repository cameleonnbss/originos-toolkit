package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.FirstStepsProgress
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
import dev.cameleonnbss.originostoolkit.ui.screens.FirstStepsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/** The three 200 % captures asked for 1.30. */
class Release130ProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 4600,
            xdpi = 160,
            ydpi = 160,
            density = AndroidDensity(160),
            fontScale = 2f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun at200(name: String, content: @Composable () -> Unit) {
        paparazzi.snapshot(name = name) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f),
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    AuraBackground(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize()) { content() }
                    }
                }
            }
        }
    }

    private fun tweak(
        id: String,
        name: String,
        summary: String,
        originOs: List<String>,
        verified: Boolean = true,
    ) = Tweak(
        id = id,
        name = name,
        category = "display",
        summary = summary,
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = verified,
        declaredOneShot = false,
        originOs = originOs,
        actions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to id, "value" to "1"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = listOf(Category("display", "Affichage", "", "")),
        tweaks = listOf(
            tweak("afficher-appuis", "Afficher les appuis", "Un point sous chaque doigt.", listOf("originos4", "originos5")),
            tweak("couleurs-vives", "Couleurs vives", "Sature l’écran et les icônes.", listOf("originos4", "originos5"), verified = false),
            tweak("ancien-mode", "Ancien mode", "Réglage réservé à OriginOS 3.", listOf("originos3")),
        ),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val vivo = DeviceSnapshot(
        manufacturer = "vivo",
        brand = "vivo",
        model = "V29",
        fingerprint = "vivo/V29",
        androidRelease = "14",
        sdk = 34,
        originOsVersion = "5.0.10",
    )

    @Test
    fun compatibilityAt200() = at200("compat-200") {
        TweaksScreen(
            state = ToolkitUiState(
                catalog = catalog,
                snapshot = vivo,
                shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                writeSettingsGranted = true,
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenHelp = {},
            onOpenTweakHelp = {},
        )
    }

    @Test
    fun journalFilterAt200() = at200("journal-filter-200") {
        JournalScreen(
            state = ToolkitUiState(
                catalog = catalog,
                shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                history = listOf(
                    Modification(
                        "1", "afficher-appuis", "Afficher les appuis", ModificationKind.APPLY,
                        "2026-12-14T20:41:03", "0", "1",
                        undoActions = listOf(
                            Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "0")),
                        ),
                    ),
                    Modification(
                        "2", "couleurs-vives", "Couleurs vives", ModificationKind.REVERT,
                        "2026-12-14T20:35:12", "1", "0",
                        undoActions = listOf(
                            Action("settings_put", mapOf("ns" to "system", "key" to "color_mode", "value" to "1")),
                        ),
                    ),
                    Modification(
                        "3", "ancien-mode", "Ancien mode", ModificationKind.UNDO,
                        "2026-12-13T18:02:44", "1", "0",
                        undoActions = listOf(
                            Action("settings_put", mapOf("ns" to "system", "key" to "old_mode", "value" to "0")),
                        ),
                    ),
                ),
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenTweaks = {},
        )
    }

    @Test
    fun firstStepsAt200() = at200("firststeps-200") {
        FirstStepsScreen(
            progress = FirstStepsProgress(
                helperReady = true,
                permissionReady = false,
                firstTweakApplied = false,
            ),
            onOpenHelp = {},
            onRetryHelper = {},
            onRequestSettings = {},
            onOpenTweaks = {},
            onClose = {},
        )
    }
}
