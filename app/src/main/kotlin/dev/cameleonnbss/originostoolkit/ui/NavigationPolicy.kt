package dev.cameleonnbss.originostoolkit.ui

/**
 * The one place that decides where a back action goes.
 *
 * Compose Navigation already owns the stack; this table only answers the two
 * questions the UI has to ask: does this page get a back arrow, and where does
 * it land if the stack is empty (a tile or a restored activity can start on a
 * page with no history). Keeping it pure means every screen's return route can
 * be tested without an emulator.
 */
object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val TWEAKS = "tweaks"
    const val REFRESH = "refresh"
    const val DEBLOAT = "debloat"
    const val ISLAND = "originisland"
    const val SETTINGS = "settings"
    const val AWESOME = "awesome"
    const val CONSOLE = "console"
    const val HELP = "help"
    const val PROFILES = "profiles"
    const val EMERGENCY = "emergency"
    const val JOURNAL = "journal"
    const val FIRST_STEPS = "firststeps"
    const val ABOUT = "about"

    /** The five tabs. Their system back closes the app when nothing is below them. */
    val TOP_LEVEL = setOf(DASHBOARD, TWEAKS, REFRESH, DEBLOAT, ISLAND)

    /**
     * Routes with their own page header and an arrow back to the page below.
     *
     * Settings is here too. Its arrow is dispatched through the back dispatcher,
     * so it closes the current pane first and leaves Settings only from the
     * index; the same gesture and the same arrow, with the right depth.
     */
    val ARROW_ROUTES = setOf(
        SETTINGS,
        AWESOME,
        CONSOLE,
        HELP,
        PROFILES,
        EMERGENCY,
        JOURNAL,
        FIRST_STEPS,
        ABOUT,
    )

    /**
     * The help page, optionally aimed at one tweak's reference entry.
     *
     * A query parameter rather than a second route constant: the page is still
     * Help, and back must return to the screen that opened it.
     */
    fun helpRoute(tweakId: String? = null): String =
        if (tweakId.isNullOrBlank()) HELP else "$HELP?tweak=$tweakId"

    /** Route without its `?arguments`, for title and back decisions. */
    fun baseRoute(route: String): String = route.substringBefore('?')

    fun isTopLevel(route: String): Boolean = baseRoute(route) in TOP_LEVEL

    fun showsBackArrow(route: String): Boolean = baseRoute(route) in ARROW_ROUTES

    /**
     * The page back should show, or null when back should leave the app.
     *
     * [previous] wins when the stack has history. Without history a secondary
     * page falls back to Home rather than closing the whole app, which is what
     * happens when a restored activity or an external entry lands on it.
     */
    fun backTarget(current: String, previous: String?): String? {
        if (previous != null && previous != current) return previous
        return if (baseRoute(current) in TOP_LEVEL) null else DASHBOARD
    }
}
