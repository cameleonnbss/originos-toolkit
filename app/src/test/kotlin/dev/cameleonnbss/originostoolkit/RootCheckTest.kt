package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.RootCheck
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootCheckTest {

    @Test
    fun `no marker means no root`() {
        assertFalse(RootCheck.detect { false })
    }

    @Test
    fun `a su binary is a marker`() {
        assertTrue(RootCheck.detect { it == "/system/bin/su" })
    }

    @Test
    fun `a magisk directory is a marker`() {
        assertTrue(RootCheck.detect { it == "/data/adb/magisk" })
    }

    @Test
    fun `a read error is not a root claim`() {
        assertFalse(
            RootCheck.detect { throw SecurityException("permission denied") },
        )
    }

    @Test
    fun `the check covers the usual install paths`() {
        assertTrue(RootCheck.PATHS.contains("/system/bin/su"))
        assertTrue(RootCheck.PATHS.contains("/system/xbin/su"))
        assertTrue(RootCheck.PATHS.contains("/data/adb/magisk"))
    }
}
