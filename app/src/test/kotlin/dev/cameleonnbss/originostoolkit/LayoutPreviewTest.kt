package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.Suggestion
import dev.cameleonnbss.originostoolkit.core.SuggestionKind
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.screens.QuickPanel
import dev.cameleonnbss.originostoolkit.ui.screens.SuggestionsCard
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

class LayoutPreviewTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            screenHeight = 1800,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 2f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun launcherIconSizes() {
        paparazzi.snapshot(name = "launcher-icon-sizes") {
            Row(
                Modifier
                    .background(Color(0xFFE9ECF1))
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(108, 72, 48).forEach { size ->
                    Box(
                        Modifier
                            .size(size.dp)
                            .clip(CircleShape),
                    ) {
                        Image(
                            painterResource(R.drawable.ic_launcher_background),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds,
                        )
                        Image(
                            painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun longRowsAtLargeFont() {
        paparazzi.snapshot(name = "long-rows-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEDF0F4))
                        .padding(12.dp),
                ) {
                    SectionGroup(title = "Pour ce téléphone") {
                        GroupRow(
                            title = "Fréquence",
                            description = "Bloquer le rafraîchissement (30/60/144/165 Hz) pour toutes les applis, même celles qui ne sont pas sur la liste blanche.",
                            trailing = { Text("144 Hz") },
                        )
                        GroupRow(
                            title = "Fréquence max",
                            description = "La valeur la plus haute que le système autorise.",
                            trailing = { Text("valeur système") },
                        )
                        GroupRow(
                            title = "Blocage des réglages",
                            description = "Nécessite l'autorisation de modifier les réglages système.",
                            trailing = {
                                Button(onClick = {}) { Text("Configurer") }
                            },
                        )
                        GroupRowLast(
                            title = "Accès accordé",
                            description = "Shizuku est actif et cette appli peut écrire les réglages.",
                            leading = { RowIcon(Icons.Filled.Lock) },
                            trailing = { Badge("ACTIF", Color(0xFF146C43)) },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun suggestionsAtLargeFont() {
        paparazzi.snapshot(name = "suggestions-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEDF0F4))
                        .padding(12.dp),
                ) {
                    SuggestionsCard(
                        suggestions = listOf(
                            Suggestion("no-access", SuggestionKind.NO_ACCESS),
                            Suggestion("originos", SuggestionKind.ORIGINOS_UNREADABLE),
                            Suggestion("headroom", SuggestionKind.REFRESH_HEADROOM),
                        ),
                        tweaks = emptyList(),
                        onPreview = {},
                        onGrantSettings = {},
                        onGrantShizuku = {},
                        onDismiss = {},
                    )
                }
            }
        }
    }

    @Test
    fun quickPanelAtLargeFont() {
        paparazzi.snapshot(name = "quick-panel-320-2x") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEDF0F4))
                        .padding(12.dp),
                ) {
                    QuickPanel(onNavigate = {})
                }
            }
        }
    }
}
