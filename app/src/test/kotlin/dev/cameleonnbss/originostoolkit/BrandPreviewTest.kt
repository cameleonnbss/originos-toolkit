package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density as ComposeDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import org.junit.Rule
import org.junit.Test

/**
 * The launcher mark, proved in the shapes a launcher actually applies.
 *
 * An adaptive icon is 108 dp of artwork with only the central 72 dp visible, so
 * every render here clips a 72 dp window and lets the 108 dp layers bleed under
 * it. That is the same geometry Android uses; a plain square snapshot would
 * hide exactly the clipping the masks cause.
 */
class BrandPreviewTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 760,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun launcherIconInThreeMasks() {
        paparazzi.snapshot(name = "icon-masks") {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE9ECF1))
                    .padding(16.dp),
            ) {
                Label("Adaptive icon, one foreground, three masks", weight = FontWeight.SemiBold, size = 15)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    masks.forEach { (name, shape) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AdaptivelyMaskedIcon(108.dp, shape)
                            Spacer(Modifier.height(8.dp))
                            Label(name)
                            Spacer(Modifier.height(10.dp))
                            AdaptivelyMaskedIcon(48.dp, shape)
                            Spacer(Modifier.height(6.dp))
                            Label("48 dp", muted = true)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun monochromeFollowsTheLauncherTint() {
        paparazzi.snapshot(name = "icon-monochrome") {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE9ECF1))
                    .padding(16.dp),
            ) {
                Label("Themed icon: the launcher supplies the colour", weight = FontWeight.SemiBold, size = 15)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    MonochromePreview(
                        plate = Color(0xFF4A4458),
                        tint = Color(0xFFD0BCFF),
                        name = "Dark wallpaper",
                    )
                    MonochromePreview(
                        plate = Color(0xFFE8DEF8),
                        tint = Color(0xFF3F2E6B),
                        name = "Light wallpaper",
                    )
                }
            }
        }
    }

    @Test
    fun notificationMatchesTheLauncher() {
        paparazzi.snapshot(name = "icon-notification-consistency") {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101418))
                    .padding(16.dp),
            ) {
                Label(
                    "Same gauge: launcher and status bar",
                    weight = FontWeight.SemiBold,
                    size = 15,
                    dark = true,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AdaptivelyMaskedIcon(48.dp, CircleShape)
                        Spacer(Modifier.height(8.dp))
                        Label("Launcher", dark = true)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painterResource(R.drawable.ic_notification),
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Label("Notification 48 dp", dark = true)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painterResource(R.drawable.ic_notification),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Label("24 dp", dark = true, muted = true)
                    }
                }
            }
        }
    }
}

/** The three masks Android launchers most often apply. */
private val masks: List<Pair<String, Shape>> = listOf(
    "Circle" to CircleShape,
    "Rounded square" to RoundedCornerShape(24.dp),
    "Squircle" to SquircleShape,
)

/**
 * A superellipse, the shape Android's adaptive-icon mask uses.
 *
 * Not a rounded rectangle: a squircle stays flatter along the sides and turns
 * harder at the corner. Drawing it from the actual curve is the only way the
 * proof shows the same silhouette a launcher produces.
 */
private object SquircleShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: ComposeDensity,
    ): Outline {
        val path = Path()
        val exponent = 2f / 4.2f
        val a = size.width / 2f
        val b = size.height / 2f
        val steps = 180
        for (step in 0..steps) {
            val t = (step.toFloat() / steps) * 2f * PI.toFloat()
            val c = cos(t)
            val s = sin(t)
            val x = a + a * sign(c) * abs(c).pow(exponent)
            val y = b + b * sign(s) * abs(s).pow(exponent)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * The 108 dp layers clipped to a 72 dp window, then masked.
 *
 * The inner 108 dp box is larger than the 72 dp mask on purpose: the outer 18 dp
 * on each side is the adaptive icon's bleed, and it must be cropped the way a
 * launcher crops it.
 */
@Composable
private fun AdaptivelyMaskedIcon(size: Dp, mask: Shape) {
    Box(Modifier.size(size).clip(mask)) {
        Box(Modifier.requiredSize(size * (108f / 72f)).align(Alignment.Center)) {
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

@Composable
private fun MonochromePreview(plate: Color, tint: Color, name: String) {
    val glyph = painterResource(R.drawable.ic_launcher_monochrome)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // The launcher scales the 108 dp layer to the icon and shows its central
        // 72 dp. Draw the layer at 1.5x inside the mask so the glyph has the
        // same size it has on a home screen, not the size of the bleed canvas.
        Box(
            Modifier.size(108.dp).clip(CircleShape).background(plate),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.requiredSize(162.dp)) {
                Image(
                    painter = glyph,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(tint),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Label(name)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(plate),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.requiredSize(72.dp)) {
                Image(
                    painter = glyph,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(tint),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Label("48 dp", muted = true)
    }
}

@Composable
private fun Label(
    text: String,
    weight: FontWeight = FontWeight.Normal,
    size: Int = 12,
    dark: Boolean = false,
    muted: Boolean = false,
) {
    val ink = when {
        dark && muted -> Color(0xFFAEB8C4)
        dark -> Color(0xFFE8ECF1)
        muted -> Color(0xFF59616E)
        else -> Color(0xFF101418)
    }
    Text(text, style = TextStyle(fontSize = size.sp, fontWeight = weight, color = ink))
}
