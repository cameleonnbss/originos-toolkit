package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.FirstSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstStepsTest {

    @Test
    fun `the three real states drive the count`() {
        val progress = FirstSteps.progress(
            helperReady = true,
            writeSettingsGranted = false,
            shellReady = true,
            firstTweakApplied = false,
        )
        assertTrue(progress.helperReady)
        assertTrue("Shizuku already covers the settings permission", progress.permissionReady)
        assertFalse(progress.complete)
        assertEquals(2, progress.doneCount)
    }

    @Test
    fun `all three done means complete`() {
        val progress = FirstSteps.progress(
            helperReady = true,
            writeSettingsGranted = true,
            shellReady = true,
            firstTweakApplied = true,
        )
        assertTrue(progress.complete)
        assertFalse(
            "a completed user must not see the automatic page",
            FirstSteps.shouldAutoShow(false, false, progress),
        )
    }

    @Test
    fun `the page opens once and never again automatically`() {
        val pending = FirstSteps.progress(false, false, false, false)
        assertTrue(FirstSteps.shouldAutoShow(false, false, pending))
        assertFalse(FirstSteps.shouldAutoShow(true, false, pending))
        assertFalse(FirstSteps.shouldAutoShow(false, true, pending))
    }
}
