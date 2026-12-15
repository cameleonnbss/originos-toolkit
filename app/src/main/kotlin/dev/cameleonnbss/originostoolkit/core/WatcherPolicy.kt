package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner

/**
 * The typed `settings` calls the per-app watcher runs.
 *
 * [ShellCall.Argv] is deliberate: the Shizuku-free path goes through
 * `SettingsShell`, which only accepts typed argv calls to the `system`
 * namespace. Raw strings were refused with "needs the shell user", so the
 * watcher could not read, apply or restore a rate with only the "modify system
 * settings" grant.
 */
object WatcherSettings {
    const val PEAK = "peak_refresh_rate"
    const val MIN = "min_refresh_rate"

    fun get(key: String): ShellCall.Argv =
        ShellCall.Argv(listOf("settings", "get", "system", key))

    fun put(key: String, value: String): ShellCall.Argv =
        ShellCall.Argv(listOf("settings", "put", "system", key, value))

    fun delete(key: String): ShellCall.Argv =
        ShellCall.Argv(listOf("settings", "delete", "system", key))
}

/**
 * Restores the two refresh-rate values captured before the watcher started.
 *
 * A saved original is cleared only when its restore command succeeded. The
 * previous code dropped both originals even when the write was refused (for
 * example after the modify-system-settings grant was revoked), so the phone's
 * own rates were lost for good and every later restore had nothing to put
 * back.
 */
object WatcherOriginals {

    /**
     * Saves the two values that are on the phone before the first write.
     *
     * A failed read is not an original. The old code stored the empty stdout
     * of a refused read, and a later restore then deleted the real setting
     * instead of putting it back. Nothing is written here, and a value that is
     * already saved is never overwritten.
     */
    fun capture(shell: ShellRunner, prefs: Prefs): Boolean {
        if (prefs.watcherOriginalPeak == null) {
            val peak = shell.exec(WatcherSettings.get(WatcherSettings.PEAK))
            if (!peak.ok) return false
            prefs.watcherOriginalPeak = peak.stdout.trim().ifEmpty { "null" }
        }
        if (prefs.watcherOriginalMin == null) {
            val min = shell.exec(WatcherSettings.get(WatcherSettings.MIN))
            if (!min.ok) return false
            prefs.watcherOriginalMin = min.stdout.trim().ifEmpty { "null" }
        }
        return true
    }

    /** True while at least one original has not been put back yet. */
    fun pending(prefs: Prefs): Boolean =
        prefs.watcherOriginalPeak != null || prefs.watcherOriginalMin != null

    /** Returns true when every saved original was restored (or none was saved). */
    fun restore(shell: ShellRunner, prefs: Prefs): Boolean {
        var restored = true
        val peak = prefs.watcherOriginalPeak
        if (peak != null) {
            val ok = shell.exec(restoreCall(peak, WatcherSettings.PEAK)).ok
            if (ok) prefs.watcherOriginalPeak = null else restored = false
        }
        val min = prefs.watcherOriginalMin
        if (min != null) {
            val ok = shell.exec(restoreCall(min, WatcherSettings.MIN)).ok
            if (ok) prefs.watcherOriginalMin = null else restored = false
        }
        return restored
    }

    private fun restoreCall(original: String, key: String): ShellCall.Argv =
        if (original.isEmpty() || original == "null") {
            WatcherSettings.delete(key)
        } else {
            WatcherSettings.put(key, original)
        }
}

/**
 * What one poll of the per-app watcher should do.
 *
 * The service keeps the Android calls — usage log, shell writes, notification —
 * and this keeps the decision, so the rules can be read in one place and pinned
 * by JVM tests without a device.
 */
sealed interface WatcherStep {

    /** Nothing to do: the display already shows what the policy wants. */
    data object Idle : WatcherStep

    /** Put back the values captured before the watcher started. */
    data object Restore : WatcherStep

    /** Pin [hz] for [packageName]. */
    data class Apply(val packageName: String, val hz: Int) : WatcherStep
}

object WatcherPolicy {

    /**
     * One poll.
     *
     * [appliedHz] is 0 when nothing is pinned, which is also the state after a
     * restore. [targetHz] is the rate configured for [foreground], or 0 when the
     * app follows the system.
     */
    fun next(
        screenOn: Boolean,
        foreground: String?,
        self: String,
        appliedPackage: String?,
        appliedHz: Int,
        targetHz: Int,
        originalsPending: Boolean = false,
    ): WatcherStep {
        // With the screen off nothing is drawn: a pinned rate buys nothing and
        // the lock screen should not inherit the rate chosen for a game. A
        // saved original also means a write may have happened, even when the
        // in-memory pin was lost with a previous process.
        if (!screenOn) {
            return if (appliedHz != 0 || originalsPending) WatcherStep.Restore else WatcherStep.Idle
        }

        // The toolkit's own screen is not the app whose rate the user wants.
        // Leaving the last app pinned until another one is known is deliberate:
        // a momentarily unreadable usage log is not a reason to drop the rate.
        // If nothing is pinned but an original is still saved, retry the
        // restore instead of waiting for an app that may never come.
        if (foreground == null || foreground == self) {
            return if (appliedHz == 0 && originalsPending) {
                WatcherStep.Restore
            } else {
                WatcherStep.Idle
            }
        }

        if (targetHz <= 0) {
            // "System default" for the app in front: give it back. A pending
            // original covers a partial write whose pin was never recorded.
            return if (appliedHz != 0 || originalsPending) WatcherStep.Restore else WatcherStep.Idle
        }
        if (foreground == appliedPackage && appliedHz == targetHz) return WatcherStep.Idle
        return WatcherStep.Apply(foreground, targetHz)
    }
}
