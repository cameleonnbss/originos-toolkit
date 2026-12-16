package dev.cameleonnbss.originostoolkit

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.StartupRecovery
import dev.cameleonnbss.originostoolkit.core.WatcherOriginals
import dev.cameleonnbss.originostoolkit.core.WatcherSettings
import dev.cameleonnbss.originostoolkit.core.shell.SettingsShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * Simulates the three ways a foreground service stops in real use: a reboot, a
 * force-stop and a revoked permission. Each test checks the saved choice, the
 * persisted rates and theme, and the watcher originals.
 */
@RunWith(RobolectricTestRunner::class)
class StartupRecoveryTest {

    private lateinit var context: Context

    @Before
    fun clean() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().commit()
        Settings.System.putString(context.contentResolver, WatcherSettings.PEAK, null)
        Settings.System.putString(context.contentResolver, WatcherSettings.MIN, null)
    }

    private fun configure(prefs: Prefs) {
        prefs.refreshWatcherEnabled = true
        prefs.setPerAppRate("com.example.game", 144)
        prefs.defaultRefreshRate = 120
        prefs.themeStyle = "expressive"
        prefs.languageTag = "fr"
        prefs.favoriteTweaks = setOf("show-touches")
        prefs.watcherOriginalPeak = "120.0"
        prefs.watcherOriginalMin = "90.0"
    }

    private fun grantSettings(allowed: Boolean) {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        shadowOf(appOps).setMode(
            AppOpsManager.OPSTR_WRITE_SETTINGS,
            Process.myUid(),
            context.packageName,
            if (allowed) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_IGNORED,
        )
    }

    @Test
    fun rebootResumesTheSavedWatcherAndKeepsEveryChoice() {
        configure(Prefs(context))
        // A reboot kills the process: new Prefs reads the same stored values.
        val afterReboot = Prefs(context)
        var watcherStarts = 0
        var overlayStarts = 0
        val outcome = StartupRecovery.resume(
            prefs = afterReboot,
            hasUsageAccess = true,
            canDrawOverlays = false,
            startWatcher = { watcherStarts++ },
            startOverlay = { overlayStarts++ },
        )
        assertTrue(outcome.watcherStarted)
        assertEquals(1, watcherStarts)
        assertEquals(0, overlayStarts)
        assertTrue(afterReboot.refreshWatcherEnabled)
        assertEquals(144, afterReboot.perAppRates()["com.example.game"])
        assertEquals(120, afterReboot.defaultRefreshRate)
        assertEquals("expressive", afterReboot.themeStyle)
        assertEquals("fr", afterReboot.languageTag)
        assertEquals(setOf("show-touches"), afterReboot.favoriteTweaks)
        assertEquals("120.0", afterReboot.watcherOriginalPeak)
        assertEquals("90.0", afterReboot.watcherOriginalMin)
    }

    @Test
    fun forceStopResumesTheServiceAndRestoresThePendingOriginals() {
        val prefs = Prefs(context)
        configure(prefs)
        prefs.overlayEnabled = true
        // The process was killed while the watcher had pinned 60 Hz.
        Settings.System.putString(context.contentResolver, WatcherSettings.PEAK, "60.0")
        Settings.System.putString(context.contentResolver, WatcherSettings.MIN, "60.0")
        grantSettings(true)

        val freshPrefs = Prefs(context)
        var watcherStarts = 0
        var overlayStarts = 0
        val outcome = StartupRecovery.resume(
            prefs = freshPrefs,
            hasUsageAccess = true,
            canDrawOverlays = true,
            startWatcher = {
                watcherStarts++
                // What the restarted watcher does first: give the old values back.
                WatcherOriginals.restore(SettingsShell(context), freshPrefs)
            },
            startOverlay = { overlayStarts++ },
        )
        assertTrue(outcome.watcherStarted)
        assertTrue(outcome.overlayStarted)
        assertEquals(1, watcherStarts)
        assertEquals(1, overlayStarts)
        assertNull("restored peak original is cleared", freshPrefs.watcherOriginalPeak)
        assertNull("restored min original is cleared", freshPrefs.watcherOriginalMin)
        assertEquals("120.0", Settings.System.getString(context.contentResolver, WatcherSettings.PEAK))
        assertEquals("90.0", Settings.System.getString(context.contentResolver, WatcherSettings.MIN))
        assertEquals(144, freshPrefs.perAppRates()["com.example.game"])
        assertEquals("expressive", freshPrefs.themeStyle)
    }

    @Test
    fun revokedPermissionWaitsThenResumesWithoutLosingSettingsOrOriginals() {
        val prefs = Prefs(context)
        configure(prefs)
        prefs.overlayEnabled = true
        grantSettings(false)

        var watcherStarts = 0
        var overlayStarts = 0
        val revoked = StartupRecovery.resume(
            prefs = prefs,
            hasUsageAccess = false,
            canDrawOverlays = false,
            startWatcher = { watcherStarts++ },
            startOverlay = { overlayStarts++ },
        )
        assertFalse(revoked.watcherStarted)
        assertFalse(revoked.overlayStarted)
        assertEquals(0, watcherStarts)
        assertEquals(0, overlayStarts)
        assertTrue("the user's watcher choice is kept", prefs.refreshWatcherEnabled)
        assertTrue("the user's overlay choice is kept", prefs.overlayEnabled)
        assertEquals(144, prefs.perAppRates()["com.example.game"])
        assertEquals(120, prefs.defaultRefreshRate)
        assertEquals("120.0", prefs.watcherOriginalPeak)
        assertEquals("90.0", prefs.watcherOriginalMin)

        // The user gives the grants back and opens the app again.
        grantSettings(true)
        var restored = false
        val back = StartupRecovery.resume(
            prefs = Prefs(context),
            hasUsageAccess = true,
            canDrawOverlays = true,
            startWatcher = {
                watcherStarts++
                restored = WatcherOriginals.restore(SettingsShell(context), prefs)
            },
            startOverlay = { overlayStarts++ },
        )
        assertTrue(back.watcherStarted)
        assertTrue(back.overlayStarted)
        assertTrue("the pending originals are restored on the next start", restored)
        assertEquals(1, watcherStarts)
        assertEquals(1, overlayStarts)
        assertNull(prefs.watcherOriginalPeak)
        assertNull(prefs.watcherOriginalMin)
        assertEquals(144, prefs.perAppRates()["com.example.game"])
        assertEquals("expressive", prefs.themeStyle)
    }
}
