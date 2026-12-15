package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.StartupPolicy
import dev.cameleonnbss.originostoolkit.core.StartupRestore
import org.junit.Assert.assertEquals
import org.junit.Test

/** What opening the app does with the two saved foreground-service switches. */
class StartupPolicyTest {

    @Test
    fun `a switch that was never turned on stays idle`() {
        assertEquals(StartupRestore.NONE, StartupPolicy.watcher(enabled = false, hasUsageAccess = true))
        assertEquals(StartupRestore.NONE, StartupPolicy.overlay(enabled = false, canDrawOverlays = true))
    }

    @Test
    fun `a saved switch starts its service again when the grant is there`() {
        assertEquals(StartupRestore.START, StartupPolicy.watcher(enabled = true, hasUsageAccess = true))
        assertEquals(StartupRestore.START, StartupPolicy.overlay(enabled = true, canDrawOverlays = true))
    }

    @Test
    fun `a revoked grant clears the switch instead of showing it as on`() {
        assertEquals(
            StartupRestore.CLEAR_PREFERENCE,
            StartupPolicy.watcher(enabled = true, hasUsageAccess = false),
        )
        assertEquals(
            StartupRestore.CLEAR_PREFERENCE,
            StartupPolicy.overlay(enabled = true, canDrawOverlays = false),
        )
    }
}
