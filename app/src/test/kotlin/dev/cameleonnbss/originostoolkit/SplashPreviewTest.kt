package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import org.junit.Rule
import org.junit.Test

/**
 * The Android 12 splash, drawn from the resources the theme uses.
 *
 * Paparazzi renders Compose, not the system splash window, so this is a faithful
 * composition of `splash_background`, `splash_icon_background` and the actual
 * launcher foreground at the platform's 240 dp / 160 dp ratio. It is not a
 * screenshot of a phone; `docs/BRAND.md` says so.
 */
class SplashPreviewTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            screenHeight = 640,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun splashScreen() {
        paparazzi.snapshot(name = "splash-screen") {
            Box(
                Modifier.fillMaxSize().background(Color(0xFF07090C)),
                contentAlignment = Alignment.Center,
            ) {
                // 240 dp canvas, 160 dp visible circle, as the platform lays it out
                // when windowSplashScreenIconBackgroundColor is set.
                Box(
                    Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0C4EB4)),
                    contentAlignment = Alignment.Center,
                ) {
                    // The platform lays the 108 dp drawable out at 240 dp and
                    // shows the central 160 dp circle: 1.5x, then the mask.
                    Box(Modifier.requiredSize(240.dp)) {
                        Image(
                            painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
