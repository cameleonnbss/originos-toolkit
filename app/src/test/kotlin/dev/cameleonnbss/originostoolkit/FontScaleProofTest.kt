package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density as AndroidDensity
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.PageHeader
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The three font scales, on the same 360 dp phone, in one look.
 *
 * These are visual proof next to [FontScaleAccessibilityTest], which is the
 * one that can fail a build. The snapshot makes the wrapping reviewable; the
 * semantics assertions make it non-negotiable.
 */
class FontScaleProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 2400,
            xdpi = 160,
            ydpi = 160,
            density = AndroidDensity(160),
            fontScale = 1f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val tweak = Tweak(
        id = "fixture",
        name = "Afficher les touches et les balayages",
        category = "display",
        summary = "Dessine un cercle blanc à l’endroit où vous touchez l’écran, pour une démo ou un test tactile.",
        details = "Un détail assez long pour occuper plusieurs lignes sans jamais être coupé au milieu d’un mot.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action(
                "settings_put",
                mapOf("ns" to "system", "key" to "fixture", "value" to "1"),
            ),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val state = ToolkitUiState(
        catalog = Catalog(
            version = 1,
            updatedAt = "",
            categories = listOf(Category("display", "Affichage", "Couleurs, luminosité et mouvements.", "")),
            tweaks = listOf(tweak),
            profiles = emptyList(),
            awesome = emptyList(),
        ),
        shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
        writeSettingsGranted = true,
        favorites = setOf("fixture"),
    )

    private fun tweaksAt(scale: Float, name: String) {
        paparazzi.snapshot(name = name) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = scale),
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    AuraBackground(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize()) {
                            TweaksScreen(
                                state = state,
                                viewModel = mock(ToolkitViewModel::class.java),
                                onOpenHelp = {},
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun tweaksAt100() = tweaksAt(1f, "font-scale-100")

    @Test
    fun tweaksAt130() = tweaksAt(1.3f, "font-scale-130")

    @Test
    fun tweaksAt200() = tweaksAt(2f, "font-scale-200")

    @Test
    fun headerAt200() {
        paparazzi.snapshot(name = "font-header-200") {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f),
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    AuraBackground(Modifier.fillMaxSize()) {
                        PageHeader(
                            page = "emergency",
                            themeStyle = ThemeStyle.ORIGIN,
                            denseText = true,
                            backVisible = true,
                            onBack = {},
                            onAwesome = {},
                            onSettings = {},
                        )
                    }
                }
            }
        }
    }
}
