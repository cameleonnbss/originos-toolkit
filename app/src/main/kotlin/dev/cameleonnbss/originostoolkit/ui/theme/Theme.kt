package dev.cameleonnbss.originostoolkit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Risk

// ---------------------------------------------------------------------------
// Palette
// ---------------------------------------------------------------------------
//
// The app's colours are the OriginOS 6 ring, taken literally. The mark sweeps
// through six hues, so the theme is built around that sweep rather than around
// one hue with tints: `BrandSweep` is the ring itself, and the two ends of it —
// coral and violet — are what the background aura and the hero surfaces use.
//
// Controls stay a single flat blue. That is not an oversight: OriginOS system
// screens are near-monochrome cards plus exactly one accent (the switches in
// *SIM settings* are one blue, nothing else competes), and the gradient is
// reserved for identity — the wordmark, the progress bar, the risk ramp.

/** The ring, sampled in the same order the launcher icon sweeps it. */
val BrandSweep: List<Color> = listOf(
    Color(0xFFFF8F35), // amber
    Color(0xFFFF5E4A), // coral
    Color(0xFFEF4E86), // rose
    Color(0xFFA94ED6), // violet
    Color(0xFF4E63E6), // indigo
    Color(0xFF3E9EE6), // azure
)

/** Warm end of the sweep — the top-right glow of the aura and the app's "hot" state. */
val BrandCoral = Color(0xFFFF5E4A)

/** Cool end of the sweep — the bottom-left glow of the aura. */
val BrandViolet = Color(0xFFA94ED6)

/** The single accent used for interactive controls, light theme. */
private val AccentLight = Color(0xFF1A6DFF)

/** The same accent lifted for dark surfaces, where the flat blue is too heavy. */
private val AccentDark = Color(0xFF5B9DFF)

private val DarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF00214D),
    primaryContainer = Color(0xFF0F3D78),
    onPrimaryContainer = Color(0xFFD3E3FF),
    inversePrimary = AccentLight,

    secondary = Color(0xFFB9A8FF),
    onSecondary = Color(0xFF2A1B5E),
    secondaryContainer = Color(0xFF3B2B78),
    onSecondaryContainer = Color(0xFFE6DEFF),

    tertiary = Color(0xFFFF8A78),
    onTertiary = Color(0xFF4E1006),
    tertiaryContainer = Color(0xFF6E2314),
    onTertiaryContainer = Color(0xFFFFDBD3),

    // Near-black, the way OriginOS renders a dark system app: the cards carry
    // the structure, so the page itself can go almost to zero.
    background = Color(0xFF07090C),
    onBackground = Color(0xFFE8ECF1),
    surface = Color(0xFF11151A),
    onSurface = Color(0xFFE8ECF1),
    surfaceVariant = Color(0xFF1E242C),
    onSurfaceVariant = Color(0xFFAEB8C4),

    // Translucent card fills, so the aura behind the page bleeds through the
    // panels instead of being covered by them.
    surfaceContainerLowest = Color(0xFF05070A),
    surfaceContainerLow = Color(0xFF0D1116),
    surfaceContainer = Color(0xFF151A22),
    surfaceContainerHigh = Color(0xFF1B2129),
    surfaceContainerHighest = Color(0xFF232A33),
    surfaceBright = Color(0xFF2B333D),
    surfaceDim = Color(0xFF07090C),

    outline = Color(0xFF3C444F),
    outlineVariant = Color(0xFF262D36),
    inverseSurface = Color(0xFFE8ECF1),
    inverseOnSurface = Color(0xFF11151A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

private val LightColors = lightColorScheme(
    primary = AccentLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF00306B),
    inversePrimary = AccentDark,

    secondary = Color(0xFF6B58DE),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7E2FF),
    onSecondaryContainer = Color(0xFF21105C),

    tertiary = Color(0xFFD93F2B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDD6),
    onTertiaryContainer = Color(0xFF5C1508),

    // The pale grey OriginOS uses behind white grouped cards, rather than pure
    // white — which is what makes the grouped-card layout read as a system app.
    background = Color(0xFFEDF0F4),
    onBackground = Color(0xFF101418),
    surface = Color(0xFFFCFDFE),
    onSurface = Color(0xFF101418),
    surfaceVariant = Color(0xFFE9EEF4),
    onSurfaceVariant = Color(0xFF59616E),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF2F5F9),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE4E8EE),

    outline = Color(0xFFAEB8C4),
    outlineVariant = Color(0xFFD7DEE7),
    inverseSurface = Color(0xFF2B3138),
    inverseOnSurface = Color(0xFFF1F3F6),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000),
)

// ---------------------------------------------------------------------------
// Expressive
// ---------------------------------------------------------------------------
//
// Material 3 Expressive is louder than M3 on purpose: colour is allowed on the
// container, not only on the control, and the type scale is heavier. The two
// brand hues that were decoration in the OriginOS look become functional here —
// violet is the primary, the ring's coral is the secondary, amber the tertiary.
private val ExpressiveLight = lightColorScheme(
    primary = Color(0xFF6236D9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = Color(0xFF21005D),
    inversePrimary = Color(0xFFCDBDFF),

    secondary = Color(0xFFC2410C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDACC),
    onSecondaryContainer = Color(0xFF3B0A00),

    tertiary = Color(0xFF8A5200),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE08C),
    onTertiaryContainer = Color(0xFF2A1800),

    background = Color(0xFFFBF6FF),
    onBackground = Color(0xFF1B1530),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1530),
    surfaceVariant = Color(0xFFEDE4FA),
    onSurfaceVariant = Color(0xFF55496C),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7EFFF),
    surfaceContainer = Color(0xFFF2E8FF),
    surfaceContainerHigh = Color(0xFFEBDFFB),
    surfaceContainerHighest = Color(0xFFE3D4F8),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFF0E6FA),

    outline = Color(0xFF7C7095),
    outlineVariant = Color(0xFFDCCFF2),
    inverseSurface = Color(0xFF322A47),
    inverseOnSurface = Color(0xFFF3EBFF),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000),
)

private val ExpressiveDark = darkColorScheme(
    primary = Color(0xFFCDBDFF),
    onPrimary = Color(0xFF31146B),
    primaryContainer = Color(0xFF4A2BA0),
    onPrimaryContainer = Color(0xFFEADDFF),
    inversePrimary = Color(0xFF6236D9),

    secondary = Color(0xFFFFB59B),
    onSecondary = Color(0xFF5B1A00),
    secondaryContainer = Color(0xFF8A3410),
    onSecondaryContainer = Color(0xFFFFDACC),

    tertiary = Color(0xFFFFD24B),
    onTertiary = Color(0xFF3F2A00),
    tertiaryContainer = Color(0xFF7A5300),
    onTertiaryContainer = Color(0xFFFFE08C),

    background = Color(0xFF120C22),
    onBackground = Color(0xFFE9E0F6),
    surface = Color(0xFF1A1230),
    onSurface = Color(0xFFE9E0F6),
    surfaceVariant = Color(0xFF2C2246),
    onSurfaceVariant = Color(0xFFCFC2E6),

    surfaceContainerLowest = Color(0xFF0D0819),
    surfaceContainerLow = Color(0xFF171028),
    surfaceContainer = Color(0xFF1E1635),
    surfaceContainerHigh = Color(0xFF251C41),
    surfaceContainerHighest = Color(0xFF2D234F),
    surfaceBright = Color(0xFF3A2F5F),
    surfaceDim = Color(0xFF120C22),

    outline = Color(0xFF8B7DA6),
    outlineVariant = Color(0xFF453A5F),
    inverseSurface = Color(0xFFE9E0F6),
    inverseOnSurface = Color(0xFF1E1635),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

// ---------------------------------------------------------------------------
// Glass
// ---------------------------------------------------------------------------
//
// A Liquid Glass reading: cool, luminous, and built from translucent layers.
// The schemes stay legible on their own — the panel look in `panelLook()` is
// what adds the translucency — because a colour scheme with alpha everywhere
// makes every text contrast check unknowable.
private val GlassLight = lightColorScheme(
    primary = Color(0xFF0A6CD6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E7FF),
    onPrimaryContainer = Color(0xFF002F5C),
    inversePrimary = Color(0xFF7CBBFF),

    secondary = Color(0xFF0F6E8C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC8EDFA),
    onSecondaryContainer = Color(0xFF002733),

    tertiary = Color(0xFFB3164A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD9E0),
    onTertiaryContainer = Color(0xFF400014),

    background = Color(0xFFE7EFF8),
    onBackground = Color(0xFF0B1220),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1220),
    surfaceVariant = Color(0xFFDCE7F2),
    onSurfaceVariant = Color(0xFF4A5A6B),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F8FD),
    surfaceContainer = Color(0xFFEDF4FB),
    surfaceContainerHigh = Color(0xFFE5EEF8),
    surfaceContainerHighest = Color(0xFFDCE8F3),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE0E9F3),

    outline = Color(0xFF7C8EA3),
    outlineVariant = Color(0xFFC6D5E4),
    inverseSurface = Color(0xFF16202C),
    inverseOnSurface = Color(0xFFEAF2FA),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000),
)

private val GlassDark = darkColorScheme(
    primary = Color(0xFF7CC0FF),
    onPrimary = Color(0xFF00325A),
    primaryContainer = Color(0xFF11497A),
    onPrimaryContainer = Color(0xFFD3E7FF),
    inversePrimary = Color(0xFF0A6CD6),

    secondary = Color(0xFF6FD6F2),
    onSecondary = Color(0xFF003642),
    secondaryContainer = Color(0xFF0B4E5F),
    onSecondaryContainer = Color(0xFFC8EDFA),

    tertiary = Color(0xFFFFB1C0),
    onTertiary = Color(0xFF5E0B24),
    tertiaryContainer = Color(0xFF8A2540),
    onTertiaryContainer = Color(0xFFFFD9E0),

    background = Color(0xFF070B12),
    onBackground = Color(0xFFE7EEF6),
    surface = Color(0xFF10161F),
    onSurface = Color(0xFFE7EEF6),
    surfaceVariant = Color(0xFF1C2633),
    onSurfaceVariant = Color(0xFFA9B8C8),

    surfaceContainerLowest = Color(0xFF05080D),
    surfaceContainerLow = Color(0xFF0C121A),
    surfaceContainer = Color(0xFF121A24),
    surfaceContainerHigh = Color(0xFF182230),
    surfaceContainerHighest = Color(0xFF1F2B3A),
    surfaceBright = Color(0xFF2A3949),
    surfaceDim = Color(0xFF070B12),

    outline = Color(0xFF5A6D80),
    outlineVariant = Color(0xFF243140),
    inverseSurface = Color(0xFFE7EEF6),
    inverseOnSurface = Color(0xFF121A24),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

// ---------------------------------------------------------------------------
// Shapes
// ---------------------------------------------------------------------------

/**
 * The shapes the OriginOS look is cut with: G2 corners, and rounder than stock
 * Material. `medium` is what every `Card` picks up, so the values here are what
 * make the whole app look like one system.
 *
 * The numbers are pinned to what the official OriginOS 6 plates measure — a
 * panel's corner spans roughly a tenth to an eighth of its own width
 * (`docs/ORIGINOS-LOOK.md`) — and then nudged up, because a G2 corner reads
 * tighter than a circular one of the same radius: at 45° it is `0.225 r` from
 * the corner point against the circle's `0.414 r`.
 */
private val OriginShapes = Shapes(
    extraSmall = G2CornerShape(12.dp),
    small = G2CornerShape(16.dp),
    medium = G2CornerShape(24.dp),
    large = G2CornerShape(30.dp),
    extraLarge = G2CornerShape(38.dp),
)

/**
 * Expressive is the opposite direction: circular corners, much larger radii and
 * a pill for the small sizes, which is what makes a row of controls read as a
 * set of pebbles rather than as a grid of boxes.
 */
private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(28.dp),
    large = RoundedCornerShape(36.dp),
    extraLarge = RoundedCornerShape(44.dp),
)

/** Glass is one silhouette at every size: a big, soft, optical corner. */
private val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(28.dp),
    large = RoundedCornerShape(34.dp),
    extraLarge = RoundedCornerShape(42.dp),
)

// ---------------------------------------------------------------------------
// Type
// ---------------------------------------------------------------------------

private fun originTypography(): Typography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
        ),
        titleLarge = base.titleLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        ),
        titleMedium = base.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
        ),
        titleSmall = base.titleSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodyLarge = base.bodyLarge.copy(
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
        ),
        bodyMedium = base.bodyMedium.copy(
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.sp,
        ),
        bodySmall = base.bodySmall.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.1.sp,
        ),
        labelLarge = base.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 0.sp,
        ),
        labelMedium = base.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 0.4.sp,
        ),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
        ),
    )
}

/** Heavier and a touch larger, the way an Expressive build sets its lists. */
private fun expressiveTypography(): Typography = originTypography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
    )
}

/** Slightly wider tracking and a lighter body, which is what glass surfaces use. */
private fun glassTypography(): Typography = originTypography().let { base ->
    base.copy(
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(letterSpacing = 0.1.sp),
        labelMedium = base.labelMedium.copy(letterSpacing = 0.7.sp),
    )
}

/** The active look, readable from any composable. */
val LocalThemeStyle = staticCompositionLocalOf { ThemeStyle.ORIGIN }

/**
 * How a panel is drawn in the active look.
 *
 * Pulled out of the components so all of them age together: a glass build
 * changes the fill, the rim and the shape in one place, and every card on every
 * screen follows.
 */
@Immutable
data class PanelLook(
    val fill: Color,
    val elevatedFill: Color,
    val border: Color,
    val borderWidth: Dp,
    val shape: Shape,
    /** True when a bright inner rim should be drawn (glass). */
    val sheen: Boolean,
)

/** The panel treatment for the active look. */
@Composable
fun panelLook(elevated: Boolean = false): PanelLook {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    return when (LocalThemeStyle.current) {
        ThemeStyle.ORIGIN -> PanelLook(
            fill = scheme.surface,
            elevatedFill = scheme.surfaceContainerHigh,
            border = scheme.outlineVariant.copy(alpha = 0.55f),
            borderWidth = 1.dp,
            shape = MaterialTheme.shapes.large,
            sheen = false,
        )
        ThemeStyle.EXPRESSIVE -> PanelLook(
            fill = if (elevated) scheme.surfaceContainerHighest else scheme.surfaceContainerLow,
            elevatedFill = scheme.primaryContainer,
            border = Color.Transparent,
            borderWidth = 0.dp,
            shape = MaterialTheme.shapes.large,
            sheen = false,
        )
        ThemeStyle.GLASS -> PanelLook(
            fill = scheme.surface.copy(alpha = if (dark) 0.62f else 0.58f),
            elevatedFill = scheme.surface.copy(alpha = if (dark) 0.74f else 0.72f),
            border = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f),
            borderWidth = 1.dp,
            shape = MaterialTheme.shapes.large,
            sheen = true,
        )
    }
}

@Composable
fun ToolkitTheme(
    style: ThemeStyle = ThemeStyle.ORIGIN,
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = when (style) {
        ThemeStyle.ORIGIN -> if (dark) DarkColors else LightColors
        ThemeStyle.EXPRESSIVE -> if (dark) ExpressiveDark else ExpressiveLight
        ThemeStyle.GLASS -> if (dark) GlassDark else GlassLight
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalThemeStyle provides style) {
        MaterialTheme(
            colorScheme = scheme,
            typography = when (style) {
                ThemeStyle.ORIGIN -> originTypography()
                ThemeStyle.EXPRESSIVE -> expressiveTypography()
                ThemeStyle.GLASS -> glassTypography()
            },
            shapes = when (style) {
                ThemeStyle.ORIGIN -> OriginShapes
                ThemeStyle.EXPRESSIVE -> ExpressiveShapes
                ThemeStyle.GLASS -> GlassShapes
            },
            content = content,
        )
    }
}

/** True when the active scheme is the dark one. */
@Composable
private fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * The background: two large, very soft radial glows — warm top-right, cool
 * bottom-left — over the page colour. It is the flat, printable stand-in for an
 * OriginOS wallpaper, and it is deliberately faint: it should read as lighting
 * on the panels, never as a colour of its own.
 *
 * Each look gets its own arrangement: the Expressive one lets the chromatic
 * hues through, and the Glass one adds a cool diagonal wash so the translucent
 * panes have something to refract. Wrap the whole navigation surface in this and
 * let scaffolds draw transparent.
 */
@Composable
fun AuraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = isDarkScheme()
    val style = LocalThemeStyle.current

    val warm: Color
    val cool: Color
    val third: Color?
    when (style) {
        ThemeStyle.ORIGIN -> {
            warm = BrandCoral.copy(alpha = if (dark) 0.20f else 0.13f)
            cool = BrandViolet.copy(alpha = if (dark) 0.18f else 0.10f)
            third = null
        }
        ThemeStyle.EXPRESSIVE -> {
            warm = BrandCoral.copy(alpha = if (dark) 0.28f else 0.20f)
            cool = BrandViolet.copy(alpha = if (dark) 0.28f else 0.18f)
            third = Color(0xFFFFC24B).copy(alpha = if (dark) 0.14f else 0.12f)
        }
        ThemeStyle.GLASS -> {
            warm = Color(0xFF7CC4FF).copy(alpha = if (dark) 0.22f else 0.30f)
            cool = Color(0xFFB79BFF).copy(alpha = if (dark) 0.20f else 0.24f)
            third = Color.White.copy(alpha = if (dark) 0.06f else 0.30f)
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val warmBrush = Brush.radialGradient(
                    colors = listOf(warm, Color.Transparent),
                    center = Offset(size.width * 0.94f, size.height * 0.02f),
                    radius = size.maxDimension * 0.85f,
                )
                val coolBrush = Brush.radialGradient(
                    colors = listOf(cool, Color.Transparent),
                    center = Offset(size.width * 0.04f, size.height * 0.94f),
                    radius = size.maxDimension * 0.80f,
                )
                val thirdBrush = third?.let { tint ->
                    Brush.radialGradient(
                        colors = listOf(tint, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f,
                    )
                }
                onDrawBehind {
                    drawRect(warmBrush)
                    drawRect(coolBrush)
                    thirdBrush?.let { drawRect(it) }
                }
            },
        content = content,
    )
}

/**
 * The brand sweep as a brush.
 *
 * Horizontal only, because that is the single place it is used — the underline
 * of the wordmark. Anything vertical can be built from [BrandSweep] directly,
 * which is public for exactly that reason.
 */
fun brandBrush(): Brush = Brush.horizontalGradient(BrandSweep)

// ---------------------------------------------------------------------------
// Semantic colours
// ---------------------------------------------------------------------------

/** Traffic-light colour for a catalog risk level, tuned for the greys. */
@Composable
fun riskColor(risk: Risk): Color = when (risk) {
    Risk.LOW -> Color(0xFF2FA36B)
    Risk.MEDIUM -> Color(0xFFD98E1F)
    Risk.HIGH -> Color(0xFFD9423A)
}

/** Colour for the "applied / not applied / unknown" marker. */
@Composable
fun stateColor(applied: Boolean?): Color = when (applied) {
    true -> Color(0xFF2FA36B)
    false -> MaterialTheme.colorScheme.outline
    null -> Color(0xFFD98E1F)
}
