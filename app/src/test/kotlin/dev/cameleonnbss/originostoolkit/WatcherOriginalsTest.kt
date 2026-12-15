package dev.cameleonnbss.originostoolkit

import android.app.AppOpsManager
import android.os.Process
import android.provider.Settings
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.WatcherOriginals
import dev.cameleonnbss.originostoolkit.core.WatcherSettings
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.SettingsShell
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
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

    /** A settings runner whose reads and writes can fail one key at a time. */
    private class ScriptedRunner : ShellRunner {
        val values = mutableMapOf<String, String>()
        val failReads = mutableSetOf<String>()
        val failWrites = mutableSetOf<String>()

        override val label = "scripted settings"
        override val level = AccessLevel.SETTINGS
        override val canWrite = true

        override fun isAvailable() = true

        override fun exec(call: ShellCall): ShellResult {
            val argv = (call as? ShellCall.Argv)?.argv
                ?: return ShellResult(call.render(), stderr = "not argv", code = 126)
            val key = argv.getOrNull(3).orEmpty()
            return when (argv.getOrNull(1)) {
                "get" -> if (key in failReads) {
                    ShellResult(call.render(), stderr = "read refused", code = 126)
                } else {
                    ShellResult(call.render(), stdout = values[key] ?: "null")
                }
                "put" -> if (key in failWrites) {
                    ShellResult(call.render(), stderr = "write refused", code = 126)
                } else {
                    values[key] = argv.getOrNull(4).orEmpty()
                    ShellResult(call.render())
                }
                "delete" -> if (key in failWrites) {
                    ShellResult(call.render(), stderr = "delete refused", code = 126)
                } else {
                    values.remove(key)
                    ShellResult(call.render())
                }
                else -> ShellResult(call.render(), stderr = "unsupported", code = 126)
            }
        }
    }

    @Test
    fun aFailedReadIsNeverStoredAsAnOriginal() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.watcherOriginalPeak = null
        prefs.watcherOriginalMin = null
        val runner = ScriptedRunner().apply {
            values[WatcherSettings.PEAK] = "120.0"
            values[WatcherSettings.MIN] = "90.0"
            failReads += WatcherSettings.PEAK
        }

        assertFalse("a refused peak read must stop the capture", WatcherOriginals.capture(runner, prefs))
        assertNull("a failed read must not become an empty original", prefs.watcherOriginalPeak)
        assertNull(prefs.watcherOriginalMin)

        runner.failReads.clear()
        runner.failReads += WatcherSettings.MIN
        assertFalse("a refused min read must stop the capture", WatcherOriginals.capture(runner, prefs))
        assertEquals("the peak that was read is kept", "120.0", prefs.watcherOriginalPeak)
        assertNull("the failed min is not stored", prefs.watcherOriginalMin)

        runner.failReads.clear()
        assertTrue("a complete read captures both originals", WatcherOriginals.capture(runner, prefs))
        assertEquals("120.0", prefs.watcherOriginalPeak)
        assertEquals("90.0", prefs.watcherOriginalMin)
    }

    @Test
    fun aPartialRestoreClearsOnlyTheKeyThatWasRestored() {
        val prefs = Prefs(RuntimeEnvironment.getApplication())
        prefs.watcherOriginalPeak = "120.0"
        prefs.watcherOriginalMin = "90.0"
        val runner = ScriptedRunner().apply {
            values[WatcherSettings.PEAK] = "60.0"
            values[WatcherSettings.MIN] = "60.0"
            failWrites += WatcherSettings.MIN
        }

        assertFalse("one refused key means the restore is not complete", WatcherOriginals.restore(runner, prefs))
        assertNull("the restored peak is cleared", prefs.watcherOriginalPeak)
        assertEquals("the refused min is kept for a retry", "90.0", prefs.watcherOriginalMin)
        assertEquals("120.0", runner.values[WatcherSettings.PEAK])
        assertEquals("60.0", runner.values[WatcherSettings.MIN])

        runner.failWrites.clear()
        assertTrue("the retry restores the remaining key", WatcherOriginals.restore(runner, prefs))
        assertNull(prefs.watcherOriginalPeak)
        assertNull(prefs.watcherOriginalMin)
        assertEquals("90.0", runner.values[WatcherSettings.MIN])
    }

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
