package dev.cameleonnbss.originostoolkit.core

/**
 * Pure decision logic for casting other apps' notifications onto the island.
 *
 * The listener service calls this with what a `StatusBarNotification` carries;
 * the function stays free of Android classes so the wire-relevant choices —
 * which template ends up posted, what the pill reads — are testable on the JVM.
 */
object IslandRecast {

    /** What the listener should post for one incoming notification. */
    data class Decision(
        val template: OriginIsland.OriginIslandTemplate,
        val progress: Int,
        val progressMax: Int,
        /** True when the notification has nothing the island could show. */
        val skip: Boolean,
    )

    /**
     * A live progress bar (music position, navigation leg) always wins: when the
     * source notification carries a running progress pair, the post becomes the
     * progress template regardless of the app's configured one. Apps without a
     * progress keep their configured template.
     */
    fun decide(
        configured: OriginIsland.OriginIslandTemplate,
        progress: Int,
        progressMax: Int,
    ): Decision =
        if (progressMax > 0 && progress in 1 until progressMax) {
            Decision(OriginIsland.OriginIslandTemplate.PROGRESS, progress, progressMax, skip = false)
        } else {
            Decision(configured, 0, 0, skip = false)
        }

    /**
     * The pill's left side names the app. The friendly label when the package
     * manager has one, the raw package name when it does not.
     */
    fun displayTitle(label: String?, packageName: String): String =
        label?.takeIf { it.isNotBlank() } ?: packageName

    /**
     * Notification text arrives as spans; flatten it and drop the blank.
     */
    fun cleanText(raw: CharSequence?): String? {
        val text = raw?.toString()?.trim()
        return text?.takeIf { it.isNotEmpty() }
    }

    /**
     * Whether [packageName] appears in a raw enabled_notification_listeners
     * value.
     *
     * That setting is a **colon-separated list** of flattened component names,
     * one per enabled listener. The previous check ran
     * ComponentName.unflattenFromString over the whole string, which parses only
     * the first entry and folds everything after the first colon into its class
     * name. So it answered "yes" when this app was the first listener and "no"
     * for every other case, including the very common one where the user already
     * had another listener enabled: the grant worked, the button just stayed on
     * screen.
     */
    fun listenerEnabled(raw: String?, packageName: String): Boolean {
        if (raw.isNullOrBlank() || packageName.isBlank()) return false
        return raw.split(':').any { entry ->
            val flat = entry.trim()
            // Require the /class part: a bare package name is not a listener,
            // and a malformed entry must not look like a match.
            flat.contains('/') && flat.substringBefore('/').trim() == packageName
        }
    }

    /** The loose bucket an app falls into, for the picker's quick filters and smart defaults. */
    enum class AppKind { MUSIC, NAVIGATION, OTHER }

    /**
     * Keyword buckets over the app's label and package — deliberately shallow.
     * No permissions, no heuristics beyond strings: a music player calls itself
     * a music player.
     */
    fun kindFor(label: String?, packageName: String): AppKind {
        val haystack = (label.orEmpty() + " " + packageName).lowercase()
        val music = listOf("music", "audio", "player", "spotify", "deezer", "soundcloud",
            "tidal", "podcast", "radio", "bandcamp", "musique", "ytmusic", "aac")
        val nav = listOf("map", "maps", "nav", "waze", "gps", "tomtom", "here", "moovit", "transit")
        return when {
            music.any { it in haystack } -> AppKind.MUSIC
            nav.any { it in haystack } -> AppKind.NAVIGATION
            else -> AppKind.OTHER
        }
    }
}
