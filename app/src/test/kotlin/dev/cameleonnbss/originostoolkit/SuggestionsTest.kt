package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.Suggestion
import dev.cameleonnbss.originostoolkit.core.SuggestionKind
import dev.cameleonnbss.originostoolkit.core.Suggestions
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The launch pass is a pure function, so it is tested as one: what it says has to
 * follow from the facts, and it must never offer the same thing twice or grow
 * into a second catalog.
 */
class SuggestionsTest {

    private fun tweak(
        id: String,
        risk: Risk = Risk.LOW,
        verified: Boolean = true,
    ) = Tweak(
        id = id,
        name = id,
        category = "display",
        summary = "",
        details = "",
        risk = risk,
        requires = Requirement.SETTINGS,
        verified = verified,
        declaredOneShot = false,
        originOs = listOf("originos6"),
        actions = emptyList(),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val vivo = DeviceSnapshot(model = "V2309A", brand = "vivo", manufacturer = "vivo")

    @Test
    fun `nothing can be written without access`() {
        val out = Suggestions.detect(snapshot = vivo, peakHz = 60f, canWrite = false, shellReady = false)
        assertTrue(out.any { it.kind == SuggestionKind.NO_ACCESS })
    }

    @Test
    fun `an unreadable OriginOS version is reported once, and only without shell`() {
        val without = Suggestions.detect(snapshot = vivo, shellReady = false, canWrite = true)
        assertEquals(1, without.count { it.kind == SuggestionKind.ORIGINOS_UNREADABLE })

        val with = Suggestions.detect(snapshot = vivo, shellReady = true, canWrite = true)
        assertFalse(with.any { it.kind == SuggestionKind.ORIGINOS_UNREADABLE })
    }

    @Test
    fun `refresh headroom needs a real gap and no pin already in force`() {
        val idle = Suggestions.detect(snapshot = vivo, peakHz = 120f, currentHz = 60f, canWrite = true)
        assertTrue(idle.any { it.tweakId == "force-max-refresh-rate" })

        val alreadyFast = Suggestions.detect(snapshot = vivo, peakHz = 120f, currentHz = 120f, canWrite = true)
        assertFalse(alreadyFast.any { it.tweakId == "force-max-refresh-rate" })

        val pinned = Suggestions.detect(
            snapshot = vivo,
            peakHz = 120f,
            currentHz = 60f,
            canWrite = true,
            frameLockHz = 60,
        )
        assertFalse(pinned.any { it.tweakId == "force-max-refresh-rate" })
    }

    @Test
    fun `starters are verified, low risk, runnable and never applied`() {
        val runnable = listOf(
            tweak("animation-speed-fast"),
            tweak("disable-ad-tracking", risk = Risk.HIGH),
            tweak("wide-back-gesture", verified = false),
            tweak("screen-timeout-30s"),
        )
        val out = Suggestions.detect(
            snapshot = vivo,
            canWrite = true,
            shellReady = true,
            runnable = runnable,
            applied = setOf("screen-timeout-30s"),
        )
        val ids = out.mapNotNull { it.tweakId }
        assertTrue("animation-speed-fast" in ids)
        assertFalse("disable-ad-tracking" in ids)
        assertFalse("wide-back-gesture" in ids)
        assertFalse("screen-timeout-30s" in ids)
    }

    @Test
    fun `dismissed suggestions stay away and the list stays short`() {
        val runnable = listOf(
            tweak("animation-speed-fast"),
            tweak("disable-ad-tracking"),
            tweak("wide-back-gesture"),
            tweak("disable-touch-sounds"),
            tweak("screen-timeout-30s"),
        )
        val out = Suggestions.detect(
            snapshot = vivo,
            canWrite = true,
            shellReady = true,
            runnable = runnable,
            dismissed = setOf("access"),
        )
        assertTrue(out.size <= Suggestions.MAX)
        assertFalse(out.any { it.id == "access" })
        assertEquals(out.size, out.map(Suggestion::id).distinct().size)
    }

    @Test
    fun `a non-vivo build is told so instead of being offered OriginOS tweaks`() {
        val pixel = DeviceSnapshot(model = "Pixel 8", brand = "google", manufacturer = "google")
        val out = Suggestions.detect(snapshot = pixel, canWrite = true, shellReady = true)
        assertTrue(out.any { it.kind == SuggestionKind.OTHER_VENDOR })
        assertFalse(out.any { it.kind == SuggestionKind.ORIGINOS_UNREADABLE })
    }
}
