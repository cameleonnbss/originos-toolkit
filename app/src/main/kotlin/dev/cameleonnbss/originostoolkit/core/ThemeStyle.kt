package dev.cameleonnbss.originostoolkit.core

import android.app.Activity
import android.content.Context
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater

/**
 * The three looks the app can wear, chosen in Settings → Appearance.
 *
 * They are not colour swaps. Each one changes the colour scheme, the corner
 * geometry, the panel treatment and the type scale together, because that is
 * what makes a look read as a design language rather than as a skin:
 *
 *  * [ORIGIN] — the app's own defaults: OriginOS G2 corners, near-monochrome
 *    plates with a hairline edge, the brand ring as the only colour.
 *  * [EXPRESSIVE] — Material 3 Expressive: chromatic tonal surfaces, much
 *    rounder corners, heavier type and the two brand hues used as real
 *    secondary/tertiary colours rather than as decoration.
 *  * [GLASS] — a Liquid Glass reading: translucent panels with a bright rim,
 *    very large radii and a cool, luminous background, so the surfaces look
 *    like they float on the aura instead of sitting on it.
 */
enum class ThemeStyle(val id: String, val label: String, val blurb: String) {
    ORIGIN("origin", "OriginOS", "G2 corners, hairline plates, one accent."),
    EXPRESSIVE("expressive", "Expressive", "Tonal colour, heavy type, very round."),
    GLASS("glass", "Liquid Glass", "Translucent panes with a bright rim.");

    companion object {
        fun fromId(id: String?): ThemeStyle = values().firstOrNull { it.id == id } ?: ORIGIN
    }
}

/** Light / dark / follow the system. */
enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromId(id: String?): ThemeMode = values().firstOrNull { it.id == id } ?: SYSTEM
    }
}

/**
 * Persists an appearance change and restarts the activity.
 *
 * Same mechanism as [AppLanguage]: the theme is read in `setContent`, so a
 * recreate is the cheapest correct way to re-resolve it — and it also drops the
 * Compose tree, which is what the panels need since their fill is decided once
 * per composition local.
 */
object AppTheme {
    fun apply(
        context: Context,
        prefs: Prefs,
        style: ThemeStyle? = null,
        mode: ThemeMode? = null,
    ) {
        style?.let { prefs.themeStyle = it.id }
        mode?.let { prefs.themeMode = it.id }
        // Home-screen components are drawn by the launcher, not by the activity
        // that is about to be recreated. Redraw them now so a placed widget
        // does not keep the previous look until the next unrelated update.
        if (style != null) runCatching { WidgetUpdater.refreshAll(context) }
        (context as? Activity)?.recreate()
    }
}
