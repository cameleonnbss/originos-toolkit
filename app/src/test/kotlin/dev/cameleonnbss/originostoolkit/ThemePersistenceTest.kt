package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.os.Looper
import dev.cameleonnbss.originostoolkit.core.AppTheme
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * The look is a saved choice, not a value that lives only in the open activity.
 *
 * These tests use a real Android `SharedPreferences` file and a real activity
 * recreation, not a fake store: the two failures that matter are "the choice
 * was never written" and "the new activity read something else".
 *
 * `ThemeProbeActivity` is the debug-only host. It resolves the look through the
 * same `Appearance.read` that `MainActivity` uses; it is not the real activity
 * because recreating that one in a JVM test never returns (the aura is an
 * infinite Compose animation).
 *
 * A phone restart cannot be produced in a JVM test. A new `Prefs` over the same
 * application and a fresh activity are the closest honest equivalent; the file
 * assertion proves the value went to disk, which is what survives a process
 * death.
 */
@RunWith(RobolectricTestRunner::class)
class ThemePersistenceTest {

    private val application: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun theSettingsWriteIsOnDiskAndReadByANewLaunch() {
        AppTheme.apply(application, Prefs(application), style = ThemeStyle.GLASS)
        shadowOf(Looper.getMainLooper()).idle()

        // A new Prefs is what a new process builds on its first line.
        val nextLaunch = Prefs(application)
        assertEquals(ThemeStyle.GLASS, ThemeStyle.fromId(nextLaunch.themeStyle))

        // And the value is really in the file, not only in the object graph.
        val saved = application.getSharedPreferences("settings", Context.MODE_PRIVATE)
        assertTrue(saved.contains("theme_style"))
        assertEquals("glass", saved.getString("theme_style", null))
    }

    @Test
    fun activityRecreationKeepsTheSavedLook() {
        val controller = Robolectric.buildActivity(ThemeProbeActivity::class.java).setup()
        val before = controller.get()
        assertEquals(ThemeStyle.ORIGIN, before.resolvedStyle)

        // Same write the Settings picker performs, then a real recreation.
        Prefs(before).themeStyle = ThemeStyle.GLASS.id
        controller.recreate()

        val after = controller.get()
        assertNotSame(before, after)
        assertEquals(ThemeStyle.GLASS, after.resolvedStyle)
        assertEquals("glass", Prefs(after).themeStyle)
    }

    @Test
    fun aFreshActivityAfterTheLastOneStoppedShowsTheSavedLook() {
        val first = Robolectric.buildActivity(ThemeProbeActivity::class.java).setup()
        Prefs(first.get()).themeStyle = ThemeStyle.EXPRESSIVE.id
        first.pause().stop().destroy()

        // A cold launch: no state is carried from the activity above.
        val second = Robolectric.buildActivity(ThemeProbeActivity::class.java).setup()
        assertEquals(ThemeStyle.EXPRESSIVE, second.get().resolvedStyle)
    }
}
