package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small typed wrapper over SharedPreferences; no dependency, no surprises. */
class Prefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Kept so a resource-backed label can be resolved without a Context argument. */
    private val prefsContext: Context = context.applicationContext

    /** Experimental tweaks stay locked until the user opts in. */
    var experimentalEnabled: Boolean
        get() = bool(KEY_EXPERIMENTAL, false)
        set(value) = prefs.edit().putBoolean(KEY_EXPERIMENTAL, value).apply()

    /**
     * Show the engineering surfaces — the console and the developer rows.
     *
     * Off by default: the toolkit is a consumer app first, and a command field
     * is the wrong first impression. Nothing here changes what the app *can* do,
     * only whether the manual controls are on screen.
     */
    var advancedMode: Boolean
        get() = bool(KEY_ADVANCED, false)
        set(value) = prefs.edit().putBoolean(KEY_ADVANCED, value).apply()

    /** Hide community-submitted entries that were never verified on hardware. */
    var verifiedOnly: Boolean
        get() = bool(KEY_VERIFIED_ONLY, false)
        set(value) = prefs.edit().putBoolean(KEY_VERIFIED_ONLY, value).apply()

    var overlayEnabled: Boolean
        get() = bool(KEY_OVERLAY, false)
        set(value) = prefs.edit().putBoolean(KEY_OVERLAY, value).apply()

    /** True after the first-steps page opened by itself once. */
    var firstStepsAutoShown: Boolean
        get() = bool(KEY_FIRST_STEPS_SHOWN, false)
        set(value) = prefs.edit().putBoolean(KEY_FIRST_STEPS_SHOWN, value).apply()

    /** True once the three steps were all true; it never auto-opens again. */
    var firstStepsCompleted: Boolean
        get() = bool(KEY_FIRST_STEPS_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_FIRST_STEPS_DONE, value).apply()

    /**
     * What the user asked for, not whether the process is alive right now.
     *
     * A foreground service does not survive a reboot or a force-stop, so this
     * stays true across one; `MainActivity.onStart` starts the watcher again
     * when the user next opens the app. Only the switch clears it.
     */
    var refreshWatcherEnabled: Boolean
        get() = bool(KEY_WATCHER, false)
        set(value) = prefs.edit().putBoolean(KEY_WATCHER, value).apply()

    /** Refresh rate (Hz) the watcher pins to apps that have no explicit entry. */
    var defaultRefreshRate: Int
        get() = int(KEY_DEFAULT_HZ, 0)
        set(value) = prefs.edit().putInt(KEY_DEFAULT_HZ, value).apply()

    /** The last app the user picked in the per-app list. */
    var lastRefreshTargetHz: Int
        get() = int(KEY_LAST_HZ, 120)
        set(value) = prefs.edit().putInt(KEY_LAST_HZ, value).apply()

    /** package name -> refresh rate, for the per-app watcher. */
    fun perAppRates(): Map<String, Int> {
        val raw = prefs.getString(KEY_PER_APP, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            json.keys().asSequence().associateWith { json.optInt(it) }
        }.getOrElse { emptyMap() }
    }

    fun setPerAppRate(packageName: String, rate: Int?) {
        val current = perAppRates().toMutableMap()
        if (rate == null || rate <= 0) current.remove(packageName) else current[packageName] = rate
        writePerAppRates(current)
    }

    /**
     * Adds the rates from a backup over the current ones.
     *
     * A merge, not a replace: an app pinned after the backup was written keeps
     * its rate, and the file only fills in what is missing or different.
     */
    fun mergePerAppRates(rates: Map<String, Int>) {
        if (rates.isEmpty()) return
        val current = perAppRates().toMutableMap()
        rates.forEach { (packageName, rate) ->
            if (rate > 0) current[packageName] = rate
        }
        writePerAppRates(current)
    }

    private fun writePerAppRates(rates: Map<String, Int>) {
        val json = JSONObject()
        rates.forEach { (key, value) -> json.put(key, value) }
        prefs.edit().putString(KEY_PER_APP, json.toString()).apply()
    }

    fun clearPerAppRates() = prefs.edit().remove(KEY_PER_APP).apply()

    /**
     * The refresh-rate values that were in place when the watcher started.
     *
     * The watcher deliberately does *not* journal its writes: it changes the
     * refresh rate dozens of times an hour and would drown the revert journal.
     * It keeps its own two originals instead and puts them back on stop.
     */
    var watcherOriginalPeak: String?
        get() = prefs.getString(KEY_WATCHER_PEAK, null)
        set(value) = prefs.edit().putString(KEY_WATCHER_PEAK, value).apply()

    var watcherOriginalMin: String?
        get() = prefs.getString(KEY_WATCHER_MIN, null)
        set(value) = prefs.edit().putString(KEY_WATCHER_MIN, value).apply()

    /**
     * BCP-47 tag of the interface language, or "" to follow Android's own
     * setting. Applied in `MainActivity.attachBaseContext`, so a change only
     * takes effect after the activity is recreated.
     */
    var languageTag: String
        get() = text(KEY_LANGUAGE, AppLanguage.SYSTEM).orEmpty()
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    /**
     * The console transcript, oldest first, kept across a restart.
     *
     * Stored as JSON rather than as a growing preference per entry: the whole
     * list is replaced in one write, so a crash cannot leave half a command.
     */
    var consoleHistory: List<ConsoleRun>
        get() = ConsoleLog.decode(text(KEY_CONSOLE_HISTORY, null))
        set(value) {
            if (value.isEmpty()) {
                clearConsoleHistory()
            } else {
                prefs.edit()
                    .putString(KEY_CONSOLE_HISTORY, ConsoleLog.encode(value))
                    .apply()
            }
        }

    fun clearConsoleHistory() = prefs.edit().remove(KEY_CONSOLE_HISTORY).apply()

    /**
     * Drops every saved app setting and returns to the first-launch defaults.
     *
     * Only this `settings` file is cleared. The journal and modification
     * history use their own files and stay intact, so the crash screen can
     * offer this reset without losing what the user exported or wants to keep.
     * Uses `commit` so the next activity reads the defaults immediately.
     */
    @android.annotation.SuppressLint("ApplySharedPref")
    fun resetSettings() {
        prefs.edit().clear().commit()
    }

    /** Which of the three looks is active; see `ThemeStyle`. */
    var themeStyle: String
        get() = text(KEY_THEME_STYLE, ThemeStyle.ORIGIN.id).orEmpty()
        set(value) = prefs.edit().putString(KEY_THEME_STYLE, value).apply()

    /** Light, dark, or follow Android. */
    var themeMode: String
        get() = text(KEY_THEME_MODE, ThemeMode.SYSTEM.id).orEmpty()
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    /**
     * High-contrast appearance: solid backgrounds, thick borders and no aura.
     * Applies to all three looks and both light and dark modes.
     */
    var highContrast: Boolean
        get() = bool(KEY_HIGH_CONTRAST, false)
        set(value) = prefs.edit().putBoolean(KEY_HIGH_CONTRAST, value).apply()

    /** True when the light/dark choice follows the two times below. */
    var darkScheduleEnabled: Boolean
        get() = bool(KEY_DARK_SCHEDULE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_SCHEDULE, value).apply()

    /** Start of the dark window, minutes after midnight. */
    var darkScheduleStart: Int
        get() = int(KEY_DARK_START, DarkSchedule.DEFAULT_START)
        set(value) = prefs.edit().putInt(KEY_DARK_START, value.coerceIn(0, 24 * 60 - 1)).apply()

    /** End of the dark window, minutes after midnight. */
    var darkScheduleEnd: Int
        get() = int(KEY_DARK_END, DarkSchedule.DEFAULT_END)
        set(value) = prefs.edit().putInt(KEY_DARK_END, value.coerceIn(0, 24 * 60 - 1)).apply()

    /** Launcher-icon alias the user picked; see `LauncherIcon`. */
    var iconStyle: String
        get() = text(KEY_ICON_STYLE, LauncherIcon.GAUGE.id).orEmpty()
        set(value) = prefs.edit().putString(KEY_ICON_STYLE, value).apply()

    /**
     * Suggestion ids the user has already put away on the dashboard.
     *
     * Keyed by the suggestion, not by the tweak: dismissing "pin 120 Hz" on a
     * phone that has since been resold should not silence it forever on a
     * different one, and the access card comes back as soon as it is relevant
     * again (a new id is used for that reason).
     */
    var dismissedSuggestions: Set<String>
        get() = strings(KEY_DISMISSED_SUGGESTIONS)
        set(value) = prefs.edit().putStringSet(KEY_DISMISSED_SUGGESTIONS, value).apply()

    /**
     * Tweaks the user starred. Kept as a set of ids, so a catalog update that
     * renames a label does not lose the choice.
     */
    var favoriteTweaks: Set<String>
        get() = strings(KEY_FAVORITES)
        set(value) = prefs.edit().putStringSet(KEY_FAVORITES, value).apply()

    /**
     * The last five searches, newest first.
     *
     * Kept as JSON in one preference so every write replaces the whole list:
     * a crash cannot leave a half-written entry, and there is no second key
     * to migrate. Blank searches are ignored and repeats move to the front.
     */
    fun recentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index -> array.optString(index) }
                .map(String::trim)
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_RECENT_SEARCHES)
        }.getOrElse { emptyList() }
    }

    fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + recentSearches())
            .distinct()
            .take(MAX_RECENT_SEARCHES)
        val array = JSONArray()
        next.forEach { array.put(it) }
        prefs.edit().putString(KEY_RECENT_SEARCHES, array.toString()).apply()
    }

    fun clearRecentSearches() = prefs.edit().remove(KEY_RECENT_SEARCHES).apply()

    /**
     * The frame rate the user pinned, or 0 when nothing is pinned. The value
     * itself lives on the device (`peak_refresh_rate`); this only lets the UI
     * say which choice is currently in force without a shell round trip.
     */
    var frameLockHz: Int
        get() = int(KEY_FRAME_LOCK, 0)
        set(value) = prefs.edit().putInt(KEY_FRAME_LOCK, value).apply()

    // -- OriginIsland recast -------------------------------------------------

    /** Whether picked apps' notifications are cast onto the island at all. */
    var islandRecastEnabled: Boolean
        get() = bool(KEY_ISLAND_RECAST, false)
        set(value) = prefs.edit().putBoolean(KEY_ISLAND_RECAST, value).apply()

    /** Package names whose notifications ride the island, in pick order. */
    fun islandApps(): List<String> {
        val raw = prefs.getString(KEY_ISLAND_APPS, null) ?: return emptyList()
        return runCatching {
            val json = org.json.JSONArray(raw)
            (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotEmpty) }
        }.getOrElse { emptyList() }
    }

    fun setIslandApps(apps: List<String>) {
        val json = org.json.JSONArray()
        apps.forEach { json.put(it) }
        prefs.edit().putString(KEY_ISLAND_APPS, json.toString()).apply()
    }

    /** package name -> right-template id for the cast; defaults to capsule. */
    fun islandAppTemplates(): Map<String, Int> {
        val raw = prefs.getString(KEY_ISLAND_TEMPLATES, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            json.keys().asSequence().associateWith { json.optInt(it) }
        }.getOrElse { emptyMap() }
    }

    fun setIslandTemplate(packageName: String, templateId: Int) {
        val current = islandAppTemplates().toMutableMap()
        current[packageName] = templateId
        setIslandTemplates(current)
    }

    /** Replaces the whole package -> template map, used when a backup is restored. */
    fun setIslandTemplates(templates: Map<String, Int>) {
        val json = JSONObject()
        templates.forEach { (key, value) -> json.put(key, value) }
        prefs.edit().putString(KEY_ISLAND_TEMPLATES, json.toString()).apply()
    }

    fun islandTemplateFor(packageName: String): OriginIsland.OriginIslandTemplate =
        OriginIsland.OriginIslandTemplate.fromId(islandAppTemplates()[packageName] ?: OriginIsland.OriginIslandTemplate.CAPSULE.id)

    /**
     * Friendly label for a stored refresh rate; 0 means "leave it alone".
     *
     * Resolved from resources rather than typed here so the label follows the
     * interface language like every other string on screen.
     */
    fun describeDefaultRate(): String = if (defaultRefreshRate <= 0) {
        prefsContext.getString(dev.cameleonnbss.originostoolkit.R.string.dash_system_default)
    } else {
        "$defaultRefreshRate Hz"
    }

    // -- tolerant reads -----------------------------------------------------

    /**
     * Reads that cannot throw.
     *
     * A preference written with one type and read with another — which happens
     * when an older build stored a string where this one expects an int, or the
     * other way round — makes `SharedPreferences` throw `ClassCastException`.
     * Read during `Application.onCreate` or in the view-model's first state that
     * kills the app before a single pixel is drawn, which is a cruel way to
     * punish an upgrade. A wrong-typed value is simply treated as absent.
     */
    private fun bool(key: String, fallback: Boolean): Boolean =
        runCatching { prefs.getBoolean(key, fallback) }.getOrDefault(fallback)

    private fun int(key: String, fallback: Int): Int =
        runCatching { prefs.getInt(key, fallback) }.getOrDefault(fallback)

    private fun text(key: String, fallback: String?): String? =
        runCatching { prefs.getString(key, fallback) }.getOrDefault(fallback)

    private fun strings(key: String): Set<String> =
        runCatching { prefs.getStringSet(key, emptySet()) }.getOrNull()?.toSet().orEmpty()

    private companion object {
        const val FILE = "settings"
        const val KEY_EXPERIMENTAL = "experimental_enabled"
        const val KEY_VERIFIED_ONLY = "verified_only"
        const val KEY_ADVANCED = "advanced_mode"
        const val KEY_OVERLAY = "overlay_enabled"
        const val KEY_FIRST_STEPS_SHOWN = "first_steps_shown"
        const val KEY_FIRST_STEPS_DONE = "first_steps_completed"
        const val KEY_WATCHER = "refresh_watcher_enabled"
        const val KEY_DEFAULT_HZ = "default_refresh_rate"
        const val KEY_LAST_HZ = "last_refresh_target_hz"
        const val KEY_PER_APP = "per_app_rates"
        const val KEY_WATCHER_PEAK = "watcher_original_peak"
        const val KEY_WATCHER_MIN = "watcher_original_min"
        const val KEY_LANGUAGE = "interface_language"
        const val KEY_CONSOLE_HISTORY = "console_history"
        const val KEY_THEME_STYLE = "theme_style"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_HIGH_CONTRAST = "high_contrast"
        const val KEY_DARK_SCHEDULE = "dark_schedule_enabled"
        const val KEY_DARK_START = "dark_schedule_start"
        const val KEY_DARK_END = "dark_schedule_end"
        const val KEY_ICON_STYLE = "launcher_icon"
        const val KEY_FRAME_LOCK = "frame_rate_lock"
        const val KEY_DISMISSED_SUGGESTIONS = "dismissed_suggestions"
        const val KEY_FAVORITES = "favorite_tweaks"
        const val KEY_ISLAND_RECAST = "island_recast_enabled"
        const val KEY_ISLAND_APPS = "island_apps"
        const val KEY_ISLAND_TEMPLATES = "island_app_templates"
        const val KEY_RECENT_SEARCHES = "recent_searches"
        const val MAX_RECENT_SEARCHES = 5
    }
}
