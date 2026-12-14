package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.Motion
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MotionTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun animatedByDefault() {
        Motion.KEYS.forEach { key ->
            Settings.Global.putFloat(context.contentResolver, key, 1f)
        }
    }

    @After
    fun restore() {
        Motion.KEYS.forEach { key ->
            Settings.Global.putFloat(context.contentResolver, key, 1f)
        }
    }

    private fun set(key: String, value: Float) {
        Settings.Global.putFloat(context.contentResolver, key, value)
    }

    @Test
    fun allThreeScalesOffMeansReduced() {
        Motion.KEYS.forEach { set(it, 0f) }
        assertTrue(Motion.isReduced(context))
        assertEquals(0, Motion.duration(context, 320))
    }

    @Test
    fun oneScaleOffIsEnough() {
        set(Settings.Global.WINDOW_ANIMATION_SCALE, 0f)
        assertTrue(Motion.isReduced(context))
    }

    @Test
    fun normalScalesKeepTheDuration() {
        assertFalse(Motion.isReduced(context))
        assertEquals(320, Motion.duration(context, 320))
    }
}
