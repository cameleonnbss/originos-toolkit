package dev.cameleonnbss.originostoolkit.core

/** Which saved services opening the app really started. */
data class StartupOutcome(
    val watcherStarted: Boolean,
    val overlayStarted: Boolean,
)

/**
 * Applies [StartupPolicy] to the two saved foreground-service switches.
 *
 * A foreground service does not survive a reboot, a force-stop or a system
 * stop, and a revoked grant stops its ability to work. The saved preference is
 * the user's choice, so opening the app either starts the service again when
 * its grant is present, waits without clearing the choice when the grant is
 * missing, or does nothing when the service was never turned on.
 *
 * Kept outside the activity so the three recovery cases can be tested without
 * a phone: the test passes its own start callbacks and checks exactly which
 * service was asked to start.
 */
object StartupRecovery {

    fun resume(
        prefs: Prefs,
        hasUsageAccess: Boolean,
        canDrawOverlays: Boolean,
        startWatcher: () -> Unit,
        startOverlay: () -> Unit,
        refreshWidgets: () -> Unit = {},
    ): StartupOutcome {
        val watcherStarted = StartupPolicy.watcher(prefs.refreshWatcherEnabled, hasUsageAccess) ==
            StartupRestore.START && runCatching(startWatcher).isSuccess
        val overlayStarted = StartupPolicy.overlay(prefs.overlayEnabled, canDrawOverlays) ==
            StartupRestore.START && runCatching(startOverlay).isSuccess
        // Widgets read the same persisted choices. Redrawing them here means a
        // reboot or a force-stop cannot leave the launcher on an old snapshot,
        // even when a grant is missing and the services wait.
        runCatching(refreshWidgets)
        return StartupOutcome(watcherStarted = watcherStarted, overlayStarted = overlayStarted)
    }
}
