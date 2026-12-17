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
    val highContrast: Boolean = false,
) {
    companion object {
        fun read(prefs: Prefs, nowMinutes: Int = DarkSchedule.minutesNow()): Appearance {
            val requested = ThemeMode.fromId(prefs.themeMode)
            val scheduled = if (prefs.darkScheduleEnabled) {
                if (DarkSchedule.isDark(
                        prefs.darkScheduleStart,
                        prefs.darkScheduleEnd,
                        nowMinutes,
                    )
                ) {
                    ThemeMode.DARK
                } else {
                    ThemeMode.LIGHT
                }
            } else {
                requested
            }
            return Appearance(
                style = ThemeStyle.fromId(prefs.themeStyle),
                mode = scheduled,
                highContrast = prefs.highContrast,
            )
        }
    }
}
