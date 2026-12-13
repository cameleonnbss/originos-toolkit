package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * One real render of a 150-row catalog.
 *
 * The viewport is made tall enough that `LazyColumn` has to compose every row,
 * which is the worst case the request asks about. Paparazzi shrinks the saved
 * image, but layout and draw both happen at the full 400 x 42000 frame. The
 * elapsed time is printed so a regression can be compared across builds; the
 * assertion only catches a hang, never a noisy millisecond count.
 */
class TweaksRenderBenchmarkTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 42000,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun oneHundredAndFiftyRows() {
        val base = AppContainer(paparazzi.context).catalog
        val many: List<Tweak> = List(150) { index ->
            val source = base.tweaks[index % base.tweaks.size]
            source.copy(
                id = "bench-${source.id}-$index",
                name = "${source.name} · ${index + 1}",
            )
        }
        val state = ToolkitUiState(
            catalog = base.copy(tweaks = many),
            shizuku = ShizukuState(),
        )
        val viewModel = mock(ToolkitViewModel::class.java)

        // Warm Compose, the renderer and the string cache on a normal viewport.
        // Without this, the first full render also pays for class loading, and
        // two measurements taken in different orders would not compare.
        paparazzi.snapshot(name = "tweaks-150-warmup") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = state.copy(catalog = base),
                        viewModel = viewModel,
                        onOpenHelp = {},
                    )
                }
            }
        }

        // What a person actually sees when the screen opens: only the rows in
        // the 1200 dp viewport are composed.
        val viewportStarted = System.nanoTime()
        paparazzi.snapshot(name = "tweaks-150-viewport") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFEDF0F4)),
                ) {
                    Box(Modifier.fillMaxWidth().height(1200.dp)) {
                        TweaksScreen(
                            state = state,
                            viewModel = viewModel,
                            onOpenHelp = {},
                        )
                    }
                }
            }
        }
        val viewportMillis = (System.nanoTime() - viewportStarted) / 1_000_000
        println("TWEAKS_VIEWPORT_MS=$viewportMillis")

        // The worst case: a viewport tall enough to force every row to compose.
        val started = System.nanoTime()
        paparazzi.snapshot(name = "tweaks-150-full") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    TweaksScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenHelp = {},
                    )
                }
            }
        }
        val millis = (System.nanoTime() - started) / 1_000_000
        println("TWEAKS_RENDER_MS=$millis")
        println("TWEAKS_LIST_SIZE=${many.size}")
        assertTrue("a full render should finish, got $millis ms", millis in 1..120_000)
    }
}
