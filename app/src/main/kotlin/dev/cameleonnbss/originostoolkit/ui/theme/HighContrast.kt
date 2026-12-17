package dev.cameleonnbss.originostoolkit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/**
 * True when the user turned on **Contraste renforcé**.
 *
 * The flag changes three things together: the colour scheme becomes solid and
 * high-contrast, panels get a thick dark/white border instead of glass or
 * shadow, and the aura turns off. Every screen reads it through `panelLook`
 * and `ToolkitTheme`, so one switch reaches the whole app.
 */
val LocalHighContrast = staticCompositionLocalOf { false }

/** Text and controls aim for WCAG AAA (7:1) in this mode, not only AA. */
internal const val HIGH_CONTRAST_TEXT = 7.0

internal fun contrastRatio(foreground: Color, background: Color): Double {
    val a = foreground.luminance().toDouble()
    val b = background.luminance().toDouble()
    return (max(a, b) + 0.05) / (min(a, b) + 0.05)
}

private fun mix(from: Color, to: Color, fraction: Float): Color = Color(
    red = from.red + (to.red - from.red) * fraction,
    green = from.green + (to.green - from.green) * fraction,
    blue = from.blue + (to.blue - from.blue) * fraction,
    alpha = 1f,
)

/**
 * Returns [foreground] or a darker/lighter version of it that clears [target]
 * against [background].
 *
 * The direction is decided by the background: light backgrounds pull the text
 * toward black, dark backgrounds pull it toward white. The hue is kept as long
 * as possible so OriginOS stays blue, Expressive violet and Glass cyan.
 */
internal fun readableOn(foreground: Color, background: Color, target: Double = HIGH_CONTRAST_TEXT): Color {
    if (contrastRatio(foreground, background) >= target) return foreground
    // Pick whichever ink reaches further on this background: a mid-tone
    // container (some dark-theme tonal surfaces are mid-luminance) can sit
    // below 0.5 and still be easier to read with black.
    val anchor = if (
        contrastRatio(Color.Black, background) >= contrastRatio(Color.White, background)
    ) {
        Color.Black
    } else {
        Color.White
    }
    var best = anchor
    for (step in 1..100) {
        val candidate = mix(foreground, anchor, step / 100f)
        if (contrastRatio(candidate, background) >= target) return candidate
        best = candidate
    }
    return best
}

/**
 * The high-contrast variant of a look's scheme.
 *
 * Each look keeps its shapes and accent hues; what changes is that pages and
 * cards become pure white or pure black, secondary text moves to 12:1 or more,
 * borders become the ink colour, and every accent role is pushed until it
 * clears 7:1 on the page. `HighContrastTest` measures all three looks in both
 * modes before this ships.
 */
internal fun highContrastScheme(base: ColorScheme, dark: Boolean): ColorScheme {
    val page = if (dark) Color.Black else Color.White
    val ink = if (dark) Color.White else Color.Black
    val caption = if (dark) Color(0xFFDCE4ED) else Color(0xFF1E252D)
    val divider = if (dark) Color(0xFF93A0AF) else Color(0xFF37414D)
    val variant = if (dark) Color(0xFF141A21) else Color(0xFFF1F3F6)
    val high = if (dark) Color(0xFF161C24) else Color(0xFFF3F5F8)
    val highest = if (dark) Color(0xFF1C2530) else Color(0xFFE7EBF0)
    // Accents are checked against the boldest container, not only the page, so
    // a link on a raised card still clears 7:1.
    fun accent(role: Color): Color = readableOn(role, highest)
    fun containerInk(role: Color, container: Color): Color = readableOn(role, container)
    // A mid-tone container cannot reach 7:1 with either black or white ink, so
    // the tinted containers are rebuilt as a small solid tint of the role over
    // the pure page. The hue survives; the luminance always leaves room for AAA.
    fun tonal(role: Color): Color = mix(role, page, if (dark) 0.82f else 0.86f)
    val primaryContainer = tonal(base.primary)
    val secondaryContainer = tonal(base.secondary)
    val tertiaryContainer = tonal(base.tertiary)
    val errorContainer = tonal(base.error)
    return base.copy(
        primary = accent(base.primary),
        onPrimary = if (dark) Color.Black else Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = containerInk(base.onPrimaryContainer, primaryContainer),
        secondary = accent(base.secondary),
        onSecondary = if (dark) Color.Black else Color.White,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = containerInk(base.onSecondaryContainer, secondaryContainer),
        tertiary = accent(base.tertiary),
        onTertiary = if (dark) Color.Black else Color.White,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = containerInk(base.onTertiaryContainer, tertiaryContainer),
        background = page,
        onBackground = ink,
        surface = page,
        onSurface = ink,
        surfaceVariant = variant,
        onSurfaceVariant = caption,
        surfaceContainerLowest = page,
        surfaceContainerLow = if (dark) Color(0xFF0C1015) else Color.White,
        surfaceContainer = if (dark) Color(0xFF0C1015) else Color.White,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceBright = if (dark) high else Color.White,
        surfaceDim = if (dark) Color.Black else highest,
        outline = ink,
        outlineVariant = divider,
        inverseSurface = ink,
        inverseOnSurface = page,
        error = accent(base.error),
        onError = if (dark) Color.Black else Color.White,
        errorContainer = errorContainer,
        onErrorContainer = containerInk(base.onErrorContainer, errorContainer),
        scrim = Color.Black,
    )
}
