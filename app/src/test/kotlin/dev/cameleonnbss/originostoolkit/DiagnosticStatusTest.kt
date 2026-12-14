package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.HelperStartMethod
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticStatusTest {

    @Test
    fun anAbsentHelperSaysSoAndExposesNoVersion() {
        val status = DiagnosticStatus()
        assertFalse(status.helperConnected)
        assertFalse(status.helperReady)
        assertNull(status.helperVersion)
        assertEquals(HelperStartMethod.NONE, status.startMethod)
    }

    @Test
    fun aPresentHelperExposesItsVersionAndHowItStarted() {
        val status = DiagnosticStatus(
            helper = ShizukuState(binderAlive = true, permissionGranted = true),
            helperVersion = 13,
            helperUid = 2000,
            appVersion = "1.28.0",
            appVersionCode = 41,
            androidRelease = "15",
            sdk = 35,
            permissions = DiagnosticPermissions(writeSettings = true),
        )
        assertTrue(status.helperConnected)
        assertTrue(status.helperReady)
        assertEquals(13, status.helperVersion)
        assertEquals(HelperStartMethod.ADB_OR_WIRELESS, status.startMethod)
        assertEquals("1.28.0", status.appVersion)
        assertEquals(41, status.appVersionCode)
        assertEquals(35, status.sdk)
        assertTrue(status.permissions.writeSettings)
        assertEquals(HelperStartMethod.ROOT, status.copy(helperUid = 0).startMethod)
    }
}
