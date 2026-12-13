package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The three looks are separate designs, not three labels for one palette.
 *
 * The saved choice itself lives in `Prefs` and is re-read by a new activity, so
 * a restart is what exercises it; this pins the identity round-trip that the
 * preference stores.
 */
class ThemeChoiceTest {

    @Test
    fun everyLookHasItsOwnId() {
        assertEquals(3, ThemeStyle.values().size)
        assertEquals(3, ThemeStyle.values().map { it.id }.distinct().size)
        assertEquals(3, ThemeStyle.values().map { it.blurb }.distinct().size)
    }

    @Test
    fun theStoredIdRoundTrips() {
        ThemeStyle.values().forEach { style ->
            assertEquals(style, ThemeStyle.fromId(style.id))
        }
        assertEquals(ThemeStyle.ORIGIN, ThemeStyle.fromId("not-a-style"))
    }
}
