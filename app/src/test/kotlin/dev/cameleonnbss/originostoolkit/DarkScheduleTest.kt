package dev.cameleonnbss.originostoolkit

import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.Appearance
import dev.cameleonnbss.originostoolkit.core.DarkSchedule
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DarkScheduleTest {

    @Test
    fun twentyOneToSevenIsDarkAtNightAndLightAtNoon() {
        val start = requireNotNull(DarkSchedule.parse("21:00"))
        val end = requireNotNull(DarkSchedule.parse("07:00"))
        assertTrue(DarkSchedule.isDark(start, end, 23 * 60))
        assertFalse(DarkSchedule.isDark(start, end, 12 * 60))
        assertTrue(DarkSchedule.isDark(start, end, 6 * 60))
        assertTrue(DarkSchedule.isDark(start, end, 21 * 60))
    }

    @Test
    fun thePreferenceSurvivesANewPrefsAndResolvesAllThreeLooks() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = Prefs(context)
        prefs.darkScheduleEnabled = true
        prefs.darkScheduleStart = 21 * 60
        prefs.darkScheduleEnd = 7 * 60

        // A new instance reads the same file, as the next launch does.
        val reopened = Prefs(context)
        assertEquals(ThemeMode.DARK, Appearance.read(reopened, 23 * 60).mode)
        assertEquals(ThemeMode.LIGHT, Appearance.read(reopened, 12 * 60).mode)

        listOf("origin", "expressive", "glass").forEach { style ->
            reopened.themeStyle = style
            assertEquals(ThemeMode.DARK, Appearance.read(Prefs(context), 23 * 60).mode)
            assertEquals(ThemeMode.LIGHT, Appearance.read(Prefs(context), 12 * 60).mode)
        }
        reopened.darkScheduleEnabled = false
        assertEquals(ThemeMode.SYSTEM, Appearance.read(Prefs(context), 23 * 60).mode)
        reopened.themeStyle = "origin"
    }
}
