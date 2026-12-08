package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AnimationScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationScaleTest {

    @Test
    fun `a scale is written the way Android writes it`() {
        // `settings get global window_animation_scale` should read back exactly
        // what the system's own developer options would have stored.
        assertEquals("0.0", AnimationScale.format(0f))
        assertEquals("0.25", AnimationScale.format(0.25f))
        assertEquals("0.5", AnimationScale.format(0.5f))
        assertEquals("0.75", AnimationScale.format(0.75f))
        assertEquals("1.0", AnimationScale.format(1f))
        assertEquals("1.5", AnimationScale.format(1.5f))
    }

    @Test
    fun `a choice writes all three scales and nothing else`() {
        val tweak = AnimationScale.tweakFor(0.5f)

        assertEquals(
            listOf(
                "window_animation_scale",
                "transition_animation_scale",
                "animator_duration_scale",
            ),
            tweak.actions.map { it.settingKey },
        )
        assertTrue(tweak.actions.all { it.namespace == "global" })
        assertTrue(tweak.actions.all { it.settingValue == "0.5" })
        assertTrue(tweak.actions.all { it.op == "settings_put" })
    }

    @Test
    fun `the inverse is left to the engine so the original value survives`() {
        val tweak = AnimationScale.tweakFor(1.25f)

        // No explicit revert: the engine reads the three keys first and rebuilds
        // the inverse from what the phone actually had.
        assertTrue(tweak.revert.isEmpty())
        assertTrue(tweak.reversible)
        assertTrue(!tweak.isOneShot)
    }

    @Test
    fun `the picker spans off to the maximum, default included`() {
        assertEquals(0f, AnimationScale.CHOICES.first())
        assertEquals(AnimationScale.MAX, AnimationScale.CHOICES.last())
        assertTrue(AnimationScale.CHOICES.contains(1f))
        // Every step is a value the slider can actually land on.
        AnimationScale.CHOICES.zipWithNext().forEach { (low, high) ->
            assertEquals(0.25f, high - low, 0.0001f)
        }
        assertEquals(AnimationScale.CHOICES.size - 2, 5)
    }

    @Test
    fun `labels name what the user is choosing`() {
        assertEquals("Off (0×)", AnimationScale.label(0f))
        assertEquals("1.0×", AnimationScale.label(1f))
        assertTrue(AnimationScale.describe(0f).contains("No window"))
        assertTrue(AnimationScale.describe(0.5f).contains("faster"))
        assertTrue(AnimationScale.describe(1.5f).contains("slower"))
    }
}
