package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AboutFacts
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.components.QuickUndoBar
import dev.cameleonnbss.originostoolkit.ui.screens.AboutPane
import dev.cameleonnbss.originostoolkit.ui.screens.RecentSearches
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test

/**
 * French renders of the three 1.26 surfaces: About with every build fact, the
 * five recent searches under an empty field, and the bottom undo bar. The real
 * composables are mounted, in all three looks and both modes.
 */
class Release126ProofTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 360,
            screenHeight = 1800,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
            locale = "fr",
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val sampleFacts = AboutFacts(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        certificateSha256 = "DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:" +
            "94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D",
        apkSha256 = "821ec1fd7a5c7ecb70afe9484a672d93946c51659c8f93e19b6d6d59c95a8f9d",
    )

    @Test
    fun aboutRecentSearchesAndQuickUndoAcrossTheThreeLooks() {
        ThemeStyle.values().forEach { style ->
            listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
                val suffix = "${style.id}-${mode.id}"

                paparazzi.snapshot(name = "about-fr-$suffix") {
                    ToolkitTheme(style, mode) {
                        AuraBackground(Modifier.fillMaxSize()) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp),
                            ) {
                                AboutPane(onOpenUrl = {}, facts = sampleFacts)
                            }
                        }
                    }
                }

                paparazzi.snapshot(name = "recent-fr-$suffix") {
                    ToolkitTheme(style, mode) {
                        AuraBackground(Modifier.fillMaxSize()) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                RecentSearches(
                                    searches = listOf("rafraîchissement", "densité", "vie privée", "audio", "island"),
                                    onSelect = {},
                                    onClear = {},
                                )
                            }
                        }
                    }
                }

                paparazzi.snapshot(name = "quick-undo-fr-$suffix") {
                    ToolkitTheme(style, mode) {
                        AuraBackground(Modifier.fillMaxSize()) {
                            Box(
                                Modifier.fillMaxSize().padding(16.dp),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                QuickUndoBar(
                                    message = "« Afficher les appuis » appliqué.",
                                    actionLabel = "Annuler",
                                    onAction = {},
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
