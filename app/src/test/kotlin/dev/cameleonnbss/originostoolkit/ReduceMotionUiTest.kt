package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.Motion
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.components.BusyIndicator
import dev.cameleonnbss.originostoolkit.ui.theme.LocalReduceMotion
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h800dp-xhdpi")
class ReduceMotionUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun reduce() {
        Motion.KEYS.forEach { Settings.Global.putFloat(context.contentResolver, it, 0f) }
    }

    @After
    fun restore() {
        Motion.KEYS.forEach { Settings.Global.putFloat(context.contentResolver, it, 1f) }
    }

    @Test
    fun theThemeExposesTheSystemChoiceAndTheBarIsShownWithoutAnimation() {
        var seen = false
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                seen = LocalReduceMotion.current
                BusyIndicator(true)
            }
        }
        compose.waitForIdle()
        assertTrue(seen)
        compose.onNodeWithTag("busy.bar").assertIsDisplayed()
    }

    @Test
    fun theBarIsAbsentWhenNotBusy() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                BusyIndicator(false)
            }
        }
        compose.onNodeWithTag("busy.bar").assertDoesNotExist()
    }
}
