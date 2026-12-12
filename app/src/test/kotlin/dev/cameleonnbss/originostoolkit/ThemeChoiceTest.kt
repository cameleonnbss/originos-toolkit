package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The selector is three looks, and the stored value is the id, not the label.
 *
 * The write itself is one `SharedPreferences` call in `Prefs`, and
 * `MainActivity` resolves the stored id on every `onCreate`. That path cannot
 * run in a JVM test: layoutlib's `SharedPreferences` editor is a stub that
 * returns null. This test covers what is testable here — the ids round trip and
 * an unknown or missing value falls back to the OriginOS look.
 */
class ThemeChoiceTest {
    @Test
    fun theSelectorOffersAllThreeLooks() {
        assertEquals(
            listOf("origin", "expressive", "glass"),
            ThemeStyle.values().map { it.id },
        )
        ThemeStyle.values().forEach {
            assertTrue("${it.name} has no label", it.label.isNotBlank())
            assertTrue("${it.name} has no blurb", it.blurb.isNotBlank())
        }
    }

    @Test
    fun aStoredLookRoundTrips() {
        ThemeStyle.values().forEach { style ->
            assertEquals(style, ThemeStyle.fromId(style.id))
        }
        // A value written by an older or newer build must not crash or turn
        // into a blank screen.
        assertEquals(ThemeStyle.ORIGIN, ThemeStyle.fromId("sepia"))
        assertEquals(ThemeStyle.ORIGIN, ThemeStyle.fromId(null))
        assertEquals(ThemeStyle.ORIGIN, ThemeStyle.fromId(""))
    }

    @Test
    fun aStoredModeRoundTrips() {
        ThemeMode.values().forEach { mode ->
            assertEquals(mode, ThemeMode.fromId(mode.id))
        }
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId("sepia"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromId(null))
    }
}
