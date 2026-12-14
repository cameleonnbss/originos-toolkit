package dev.cameleonnbss.originostoolkit.core

import java.util.Calendar

/**
 * The automatic dark window. Pure arithmetic so a test can stand at 23:00 and
 * at noon without waiting for a clock.
 */
object DarkSchedule {

    const val DEFAULT_START = 21 * 60
    const val DEFAULT_END = 7 * 60

    fun parse(text: String): Int? {
        val parts = text.trim().split(':')
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun format(minutes: Int): String = "%02d:%02d".format(
        (minutes.coerceIn(0, 24 * 60 - 1)) / 60,
        minutes.coerceIn(0, 24 * 60 - 1) % 60,
    )

    /** True when [now] is inside [start, end), including a window over midnight. */
    fun isDark(start: Int, end: Int, now: Int): Boolean {
        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    fun minutesNow(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }
}
