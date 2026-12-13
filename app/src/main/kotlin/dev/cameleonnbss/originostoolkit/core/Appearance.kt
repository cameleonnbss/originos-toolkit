package dev.cameleonnbss.originostoolkit.core

/**
 * The look and light/dark mode resolved from the saved preferences.
 *
 * One function, used by the activity and by the recreation test: a restart and
 * an activity recreation both resolve the same two values from disk, so a test
 * of this function is a test of what the next screen will wear.
 */
data class Appearance(
    val style: ThemeStyle,
    val mode: ThemeMode,
) {
    companion object {
        fun read(prefs: Prefs): Appearance = Appearance(
            style = ThemeStyle.fromId(prefs.themeStyle),
            mode = ThemeMode.fromId(prefs.themeMode),
        )
    }
}
