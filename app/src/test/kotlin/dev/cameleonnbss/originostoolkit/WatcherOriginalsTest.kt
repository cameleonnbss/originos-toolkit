package dev.cameleonnbss.originostoolkit

import android.app.AppOpsManager
import android.os.Process
import android.provider.Settings
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.WatcherOriginals
import dev.cameleonnbss.originostoolkit.core.WatcherSettings
import dev.cameleonnbss.originostoolkit.core.shell.SettingsShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * A failed restore must not erase the refresh-rate originals the watcher saved.
 *
 * Without the write grant, the old code cleared both preferences even though
 * the `settings put` commands were refused. The phone's own rates were then
 * lost and a later restore had nothing to write back.
 */
@RunWith(RobolectricTestRunner::class)
class WatcherOriginalsTest {

    @Test
    fun aRefusedRestoreKeepsTheOriginalsAndALaterGrantRestoresThem() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = Prefs(context)
        val resolver = context.contentResolver
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val uid = Process.myUid()
        val pkg = context.packageName
        fun setGrant(allowed: Boolean) {
            shadowOf(appOps).setMode(
                AppOpsManager.OPSTR_WRITE_SETTINGS,
                uid,
                pkg,
                if (allowed) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_IGNORED,
            )
        }

        setGrant(true)
        Settings.System.putString(resolver, WatcherSettings.PEAK, "120.0")
        Settings.System.putString(resolver, WatcherSettings.MIN, "90.0")
        // The watcher has pinned both keys at 60 Hz.
        Settings.System.putString(resolver, WatcherSettings.PEAK, "60.0")
        Settings.System.putString(resolver, WatcherSettings.MIN, "60.0")
        prefs.watcherOriginalPeak = "120.0"
        prefs.watcherOriginalMin = "90.0"

        setGrant(false)
        val shell = SettingsShell(context)
        assertFalse("the write grant must be seen as revoked", shell.canWrite)
        assertFalse("a refused restore must report failure", WatcherOriginals.restore(shell, prefs))
        assertEquals("peak original must survive a refused restore", "120.0", prefs.watcherOriginalPeak)
        assertEquals("min original must survive a refused restore", "90.0", prefs.watcherOriginalMin)
        assertEquals("60.0", Settings.System.getString(resolver, WatcherSettings.PEAK))

        setGrant(true)
        assertTrue("a granted restore must succeed", WatcherOriginals.restore(shell, prefs))
        assertNull("peak original is cleared only after success", prefs.watcherOriginalPeak)
        assertNull("min original is cleared only after success", prefs.watcherOriginalMin)
        assertEquals("120.0", Settings.System.getString(resolver, WatcherSettings.PEAK))
        assertEquals("90.0", Settings.System.getString(resolver, WatcherSettings.MIN))
    }
}
