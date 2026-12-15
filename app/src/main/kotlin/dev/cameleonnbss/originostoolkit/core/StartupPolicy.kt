package dev.cameleonnbss.originostoolkit.core

/** What opening the app should do with a switch that was left on. */
enum class StartupRestore {
    /** Start the service again. */
    START,

    /** The grant is gone: turn the saved switch off instead of lying. */
    CLEAR_PREFERENCE,

    /** The user never turned this on. */
    NONE,
}

/**
 * The startup rules for the two foreground services.
 *
 * A foreground service does not survive a reboot or a force-stop. The saved
 * preference records what the user asked for, so opening the app has to either
 * start the service again or clear the switch when its grant was revoked.
 */
object StartupPolicy {

    fun overlay(enabled: Boolean, canDrawOverlays: Boolean): StartupRestore =
        restore(enabled, canDrawOverlays)

    fun watcher(enabled: Boolean, hasUsageAccess: Boolean): StartupRestore =
        restore(enabled, hasUsageAccess)

    private fun restore(enabled: Boolean, allowed: Boolean): StartupRestore = when {
        !enabled -> StartupRestore.NONE
        allowed -> StartupRestore.START
        else -> StartupRestore.CLEAR_PREFERENCE
    }
}
