package dev.cameleonnbss.originostoolkit.core

/** What opening the app should do with a switch that was left on. */
enum class StartupRestore {
    /** Start the service again. */
    START,

    /**
     * The grant is gone: keep the saved switch, do not start the service yet.
     * When the grant comes back, the next [START] resumes the work and restores
     * any original values the watcher still holds.
     */
    WAIT_FOR_GRANT,

    /** The user never turned this on. */
    NONE,
}

/**
 * The startup rules for the two foreground services.
 *
 * A foreground service does not survive a reboot or a force-stop. The saved
 * preference records what the user asked for, so opening the app has to start
 * the service again when its grant is there, and keep the choice untouched
 * while a revoked grant is missing.
 */
object StartupPolicy {

    fun overlay(enabled: Boolean, canDrawOverlays: Boolean): StartupRestore =
        restore(enabled, canDrawOverlays)

    fun watcher(enabled: Boolean, hasUsageAccess: Boolean): StartupRestore =
        restore(enabled, hasUsageAccess)

    private fun restore(enabled: Boolean, allowed: Boolean): StartupRestore = when {
        !enabled -> StartupRestore.NONE
        allowed -> StartupRestore.START
        else -> StartupRestore.WAIT_FOR_GRANT
    }
}
