package dev.cameleonnbss.originostoolkit

import android.app.AppOpsManager
import android.os.Process
import dev.cameleonnbss.originostoolkit.core.WatcherSettings
import dev.cameleonnbss.originostoolkit.core.shell.SettingsShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * The per-app refresh watcher must work with only the "modify system settings"
 * grant, with no Shizuku.
 *
 * The watcher used raw command strings, which SettingsShell refuses because it
 * only accepts typed argv calls. These tests run the exact [WatcherSettings]
 * calls through the real SettingsShell and check the device values change.
 */
@RunWith(RobolectricTestRunner::class)
class WatcherSettingsTest {

    @Test
    fun theWatcherCanReadWriteAndDeleteRatesWithoutShizuku() {
        val context = RuntimeEnvironment.getApplication()
        val appOps = context.getSystemService(AppOpsManager::class.java)
        shadowOf(appOps).setMode(
            AppOpsManager.OPSTR_WRITE_SETTINGS,
            Process.myUid(),
            context.packageName,
            AppOpsManager.MODE_ALLOWED,
        )
        val shell = SettingsShell(context)

        val put = shell.exec(WatcherSettings.put(WatcherSettings.PEAK, "90.0"))
        assertTrue("the peak write must succeed without Shizuku: ${put.output}", put.ok)

        val peak = shell.exec(WatcherSettings.get(WatcherSettings.PEAK))
        assertTrue("the peak read must succeed without Shizuku: ${peak.output}", peak.ok)
        assertEquals("90.0", peak.stdout.trim())

        val min = shell.exec(WatcherSettings.put(WatcherSettings.MIN, "90.0"))
        assertTrue("the min write must succeed without Shizuku: ${min.output}", min.ok)
        val minRead = shell.exec(WatcherSettings.get(WatcherSettings.MIN))
        assertTrue(minRead.ok)
        assertEquals("90.0", minRead.stdout.trim())

        val delete = shell.exec(WatcherSettings.delete(WatcherSettings.PEAK))
        assertTrue("the original can be deleted again: ${delete.output}", delete.ok)
        val gone = shell.exec(WatcherSettings.get(WatcherSettings.PEAK))
        assertTrue(gone.ok)
        assertEquals("null", gone.stdout.trim())
    }
}
