package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.provider.Settings

/**
 * Android's system animation preference, not the app's own speed tweak.
 *
 * Settings → Accessibility → Remove animations writes all three `global`
 * scales to 0. A phone may also have only one of them at 0 through the
 * developer options, so any zero counts as "reduce motion".
 */
object Motion {

    val KEYS = listOf(
        Settings.Global.ANIMATOR_DURATION_SCALE,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        Settings.Global.WINDOW_ANIMATION_SCALE,
    )

    fun isReduced(context: Context): Boolean = KEYS.any { key ->
        runCatching {
            Settings.Global.getFloat(context.contentResolver, key, 1f) == 0f
        }.getOrDefault(false)
    }

    /** The animation duration to use: zero means a snap, not a skipped state. */
    fun duration(context: Context, millis: Int): Int =
        if (isReduced(context)) 0 else millis
}
