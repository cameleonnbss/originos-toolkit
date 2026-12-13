package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

/**
 * One focused surface per look, at the size the phone shows them.
 *
 * The screenshots change only when these controls change. The rest of the app
 * can move without making a before/after pair impossible to compare.
 */
class SurfaceProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 420,
            screenHeight = 420,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun shot(name: String, style: ThemeStyle, mode: ThemeMode, content: @androidx.compose.runtime.Composable () -> Unit) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(style, mode) {
                AuraBackground(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().padding(16.dp)) { content() }
                }
            }
        }
    }

    @Test
    fun glassSearchLight() = shot("surface-glass-search-light", ThemeStyle.GLASS, ThemeMode.LIGHT) {
        SearchField(
            value = "",
            onValueChange = {},
            placeholder = "Rechercher un tweak, un id ou un résumé",
        )
    }

    @Test
    fun glassSearchDark() = shot("surface-glass-search-dark", ThemeStyle.GLASS, ThemeMode.DARK) {
        SearchField(
            value = "",
            onValueChange = {},
            placeholder = "Rechercher un tweak, un id ou un résumé",
        )
    }

    @Test
    fun expressiveFiltersLight() = shot("surface-expressive-filters-light", ThemeStyle.EXPRESSIVE, ThemeMode.LIGHT) {
        PillRow(
            options = listOf(
                "no-shizuku" to "Sans Shizuku",
                "favorites" to "Favoris",
                "applied" to "Déjà appliqués",
            ),
            selected = "favorites",
            onSelect = {},
            allLabel = "Tous",
        )
    }

    @Test
    fun expressiveFiltersDark() = shot("surface-expressive-filters-dark", ThemeStyle.EXPRESSIVE, ThemeMode.DARK) {
        PillRow(
            options = listOf(
                "no-shizuku" to "Sans Shizuku",
                "favorites" to "Favoris",
                "applied" to "Déjà appliqués",
            ),
            selected = "favorites",
            onSelect = {},
            allLabel = "Tous",
        )
    }
}
