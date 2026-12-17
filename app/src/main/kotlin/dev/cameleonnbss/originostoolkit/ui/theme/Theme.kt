package dev.cameleonnbss.originostoolkit.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
private val AccentLight = Color(0xFF0F5ED9)

/** The same accent lifted for dark surfaces, where the flat blue is too heavy. */
private val AccentDark = Color(0xFF5B9DFF)

internal val DarkColors = darkColorScheme(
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

    // 3.4:1 against the darkest aura, not only against the page. The old
    // #606B79 fell to 2.65:1 where the coral glow is strongest.
    outline = Color(0xFF74808F),
    outlineVariant = Color(0xFF262D36),
    inverseSurface = Color(0xFFE8ECF1),
    inverseOnSurface = Color(0xFF11151A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

internal val LightColors = lightColorScheme(
    primary = AccentLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF00306B),
    inversePrimary = AccentDark,

    secondary = Color(0xFF6B58DE),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7E2FF),
    onSecondaryContainer = Color(0xFF21105C),

    tertiary = Color(0xFFCC3A28),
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

    // The field border is a control boundary: 3:1 over the aura, not only
    // over the page. #7F8B99 measured 2.65:1 over the strongest tint.
    outline = Color(0xFF6B7785),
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
internal val ExpressiveLight = lightColorScheme(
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

internal val ExpressiveDark = darkColorScheme(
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
internal val GlassLight = lightColorScheme(
    // Deep enough that the accent also passes as text on its own 14% badge
    // tint (4.5:1), not only as a button fill with white on it.
    primary = Color(0xFF075FBF),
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
    onSurfaceVariant = Color(0xFF3F4F60),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F8FD),
    surfaceContainer = Color(0xFFEDF4FB),
    surfaceContainerHigh = Color(0xFFE5EEF8),
    surfaceContainerHighest = Color(0xFFDCE8F3),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE0E9F3),

    // Glass fields sit on the blue aura: #7C8EA3 measured 2.73:1 there.
    outline = Color(0xFF66798E),
    outlineVariant = Color(0xFFC6D5E4),
    inverseSurface = Color(0xFF16202C),
    inverseOnSurface = Color(0xFFEAF2FA),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000),
)

internal val GlassDark = darkColorScheme(
    primary = Color(0xFF7CC0FF),
    onPrimary = Color(0xFF00325A),
    primaryContainer = Color(0xFF11497A),
    onPrimaryContainer = Color(0xFFD3E7FF),
    inversePrimary = Color(0xFF075FBF),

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
    onSurfaceVariant = Color(0xFFB7C6D5),

    surfaceContainerLowest = Color(0xFF05080D),
    surfaceContainerLow = Color(0xFF0C121A),
    surfaceContainer = Color(0xFF121A24),
    surfaceContainerHigh = Color(0xFF182230),
    surfaceContainerHighest = Color(0xFF1F2B3A),
    surfaceBright = Color(0xFF2A3949),
    surfaceDim = Color(0xFF070B12),

    // On the dark blue glow #5A6D80 measured 2.39:1; this keeps the rim
    // visible without turning it into a white line.
    outline = Color(0xFF78899D),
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

/**
 * Glass is one optical silhouette, with a tighter return corner at the bottom
 * end. A repeated circle at every corner reads as "rounded Material"; the small
 * fourth corner is what makes a pane read as a poured piece of glass.
 */
private val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomEnd = 10.dp,
        bottomStart = 28.dp,
    ),
    large = RoundedCornerShape(
        topStart = 34.dp,
        topEnd = 34.dp,
        bottomEnd = 12.dp,
        bottomStart = 34.dp,
    ),
    extraLarge = RoundedCornerShape(
        topStart = 42.dp,
        topEnd = 42.dp,
        bottomEnd = 14.dp,
        bottomStart = 42.dp,
    ),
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
        // The three label sizes and titleSmall were below the Material 3 ramp
        // (10/11/13 sp). On a 320 dp phone that is caption-sized body text —
        // repo names, app chips and the quick-panel labels were the smallest
        // text on screen. They now use the platform minimums.
        titleSmall = base.titleSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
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
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.4.sp,
        ),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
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
 * The specular position for every Liquid Glass pane on screen, 0..1.
 *
 * One animation in [ToolkitTheme] drives all panes. Giving each card its own
 * infinite transition made a screen with ten glass panels run ten independent
 * animation clocks for a highlight that moves once every eleven seconds. The
 * value is exposed as a [State] and read during draw, not during composition,
 * so the highlight move does not recompose the screen every frame.
 *
 * `users` counts the panes currently on screen: with none, [ToolkitTheme]
 * starts no animation at all (a settings screen in Liquid Glass with no glass
 * pane costs no clock, and a JVM activity test stays idle). The default
 * instance holds the midpoint, which is what a static render or Reduced Motion
 * shows.
 */
@Stable
class GlassDrift internal constructor() {
    internal var users by mutableIntStateOf(0)
    internal var position: State<Float> = mutableFloatStateOf(0.5f)
}

private val DefaultGlassDrift = GlassDrift()
val LocalGlassDrift = staticCompositionLocalOf { DefaultGlassDrift }

/**
 * How much of the background a glass pane shows through it.
 *
 * High enough that captions stay at 4.5:1 over a saturated background — the
 * old 0.58 let a coral glow through and dropped grey text to 4.39:1 — and low
 * enough that the pane still reads as glass. The elevated value is used for the
 * dock and the hero, where a little more body helps the content stand out.
 * `ThemeContrastTest` composites these values over every brand hue, white and
 * black before it calls them safe.
 */
internal object GlassPane {
    const val FILL_LIGHT = 0.76f
    const val FILL_DARK = 0.84f
    const val ELEVATED_LIGHT = 0.84f
    const val ELEVATED_DARK = 0.90f
}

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
    /** A real drop shadow, in dp. Expressive floats; OriginOS stays flat. */
    val elevation: Dp,
)

/** The panel treatment for the active look. */
@Composable
fun panelLook(elevated: Boolean = false): PanelLook {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    if (LocalHighContrast.current) {
        // Solid plate, 2 dp ink border, no glass refraction and no shadow. One
        // shape reads the same in bright light and at low vision.
        return PanelLook(
            fill = scheme.surface,
            elevatedFill = scheme.surface,
            border = scheme.onSurface,
            borderWidth = 2.dp,
            shape = MaterialTheme.shapes.large,
            sheen = false,
            elevation = 0.dp,
        )
    }
    return when (LocalThemeStyle.current) {
        ThemeStyle.ORIGIN -> PanelLook(
            fill = scheme.surface,
            elevatedFill = scheme.surfaceContainerHigh,
            border = scheme.outlineVariant.copy(alpha = 0.55f),
            borderWidth = 1.dp,
            shape = MaterialTheme.shapes.large,
            sheen = false,
            elevation = 0.dp,
        )
        ThemeStyle.EXPRESSIVE -> PanelLook(
            fill = if (elevated) scheme.surfaceContainerHighest else scheme.surfaceContainerLow,
            elevatedFill = scheme.primaryContainer,
            border = Color.Transparent,
            borderWidth = 0.dp,
            shape = MaterialTheme.shapes.large,
            sheen = false,
            // Material 3 Expressive is tonal *and* lifted; a flat tonal card is
            // indistinguishable from a tinted OriginOS plate at a glance.
            elevation = 6.dp,
        )
        ThemeStyle.GLASS -> PanelLook(
            fill = scheme.surface.copy(
                alpha = if (dark) GlassPane.FILL_DARK else GlassPane.FILL_LIGHT,
            ),
            elevatedFill = scheme.surface.copy(
                alpha = if (dark) GlassPane.ELEVATED_DARK else GlassPane.ELEVATED_LIGHT,
            ),
            // The pane draws its own lit rim; a second Card border would read as
            // a double frame, so the Card border is switched off for glass.
            border = if (dark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.88f),
            borderWidth = 0.dp,
            shape = MaterialTheme.shapes.large,
            sheen = true,
            elevation = 4.dp,
        )
    }
}

@Composable
fun ToolkitTheme(
    style: ThemeStyle = ThemeStyle.ORIGIN,
    mode: ThemeMode = ThemeMode.SYSTEM,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val baseScheme = when (style) {
        ThemeStyle.ORIGIN -> if (dark) DarkColors else LightColors
        ThemeStyle.EXPRESSIVE -> if (dark) ExpressiveDark else ExpressiveLight
        ThemeStyle.GLASS -> if (dark) GlassDark else GlassLight
    }
    val scheme = if (highContrast) highContrastScheme(baseScheme, dark) else baseScheme
    val reduceMotion = rememberReduceMotion()
    // One drifting highlight shared by every glass pane on screen, and none at
    // all outside the glass look, when the system asks for reduced motion or
    // when no glass pane is registered. The caller gets the State itself and
    // reads it in the draw phase, so the eleven-second move never recomposes
    // the app every frame.
    val glassDrift = remember { GlassDrift() }
    val glassUsers = glassDrift.users
    val idle = reduceMotion || style != ThemeStyle.GLASS || glassUsers == 0
    val driftPosition: State<Float> = if (idle) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        val transition = rememberInfiniteTransition(label = "glass-drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            // A highlight that crosses the pane every nine seconds reads as a
            // wobble when several cards share the screen.
            animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Reverse),
            label = "specular",
        )
    }
    glassDrift.position = driftPosition
    androidx.compose.runtime.CompositionLocalProvider(
        LocalThemeStyle provides style,
        LocalReduceMotion provides reduceMotion,
        LocalHighContrast provides highContrast,
        LocalGlassDrift provides glassDrift,
    ) {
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
    val highContrast = LocalHighContrast.current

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

    // High contrast turns the aura off: the glows are the main reason a caption
    // can sit on a lighter patch than the page colour. A flat pure page is the
    // most predictable backdrop there is.
    val fieldWarm = if (highContrast) Color.Transparent else warm
    val fieldCool = if (highContrast) Color.Transparent else cool
    val fieldThird = if (highContrast) null else third

    // The page colour is painted opaquely before anything else. The glows are
    // translucent by design and the scaffolds above this one are transparent,
    // so without this rect the window has no backing layer at all: on some
    // devices (and during the launcher's open animation) the previous screen
    // stays visible *through* the app, which reads as doubled, ghosted text.
    val page = MaterialTheme.colorScheme.background

    // The field is published as data before the first layout (with a zero size),
    // then re-published once the real size is known. Panes read it through
    // `LocalAuraField`, so a card born before the first measure still draws the
    // right refraction on its next frame.
    var canvas by remember { mutableStateOf(Size.Zero) }
    val field = remember(canvas, fieldWarm, fieldCool, fieldThird) {
        AuraField(canvas, auraGlows(canvas, fieldWarm, fieldCool, fieldThird))
    }

    CompositionLocalProvider(LocalAuraField provides field) {
        Box(
            modifier
                .fillMaxSize()
                // A solid backing layer that exists independently of the draw
                // pass: even before the first frame is composed, and even on
                // devices where the draw-behind rect is skipped, the window
                // shows an opaque page instead of the previous app's screen.
                .background(page)
                .onGloballyPositioned { coordinates ->
                    val size = Size(
                        coordinates.size.width.toFloat(),
                        coordinates.size.height.toFloat(),
                    )
                    if (size != canvas) canvas = size
                }
                .drawWithCache {
                    // Draw from the actual draw size rather than from `field`,
                    // which is published from the (possibly stale) canvas state
                    // and can still hold zero-radius glows on the first frame.
                    val brushes = auraGlows(size, fieldWarm, fieldCool, fieldThird).map { glow ->
                        Brush.radialGradient(
                            colors = listOf(glow.color, Color.Transparent),
                            center = glow.center,
                            radius = glow.radius.coerceAtLeast(1f),
                        )
                    }
                    onDrawBehind {
                        drawRect(page)
                        brushes.forEach { drawRect(it) }
                    }
                },
            content = content,
        )
    }
}

/**
 * The light field the aura paints, in the aura's own coordinates.
 *
 * Kept as data rather than as a draw call because the glass panes have to
 * *reuse* the very same geometry: a pane that guessed at what is behind it would
 * be a grey box with a white edge, which is what the first Liquid Glass pass
 * was. Sampling this list is what makes the light behind a card visibly bend.
 */
@Immutable
data class AuraGlow(val center: Offset, val radius: Float, val color: Color)

@Immutable
data class AuraField(val size: Size, val glows: List<AuraGlow>)

/** The aura currently on screen, readable by any panel below it. */
val LocalAuraField = staticCompositionLocalOf<AuraField?> { null }

/**
 * The three glows of the aura, in paint order, for a given canvas size.
 *
 * One function, used by both the background and the panes, so a change of
 * geometry can never make the refraction disagree with the light source.
 */
private fun auraGlows(size: Size, warm: Color, cool: Color, third: Color?): List<AuraGlow> {
    // A zero-sized canvas (before the first layout pass) would yield a zero
    // radius, and RadialGradient rejects a non-positive ending radius with an
    // IllegalArgumentException. Bail out in that case; the aura is redrawn
    // once the real size is known.
    if (size.width <= 0f || size.height <= 0f || size.maxDimension <= 0f) {
        return emptyList()
    }
    val glows = mutableListOf(
        AuraGlow(
            center = Offset(size.width * 0.94f, size.height * 0.02f),
            radius = size.maxDimension * 0.85f,
            color = warm,
        ),
        AuraGlow(
            center = Offset(size.width * 0.04f, size.height * 0.94f),
            radius = size.maxDimension * 0.80f,
            color = cool,
        ),
    )
    if (third != null) {
        glows += AuraGlow(
            center = Offset(size.width * 0.15f, size.height * 0.10f),
            radius = size.maxDimension * 0.55f,
            color = third,
        )
    }
    return glows
}

/**
 * A pane of liquid glass.
 *
 * Four optical layers, in the order a real pane shows them:
 *
 *  1. **transmission** — the tinted fill.
 *  2. **refraction** — the aura behind the pane, resampled through a magnifying
 *     lens: each glow's centre is pushed away from the pane's own centre by
 *     [LENS] and its radius grows by the same factor, so the light bends the way
 *     a thick bevelled edge bends it. This is the part that is actually computed
 *     from the background rather than imitated.
 *  3. **dispersion** — a hairline of the brand sweep along the rim, the way a
 *     glass edge splits white light into colour. Alpha is kept low (it is an
 *     edge, not a rainbow).
 *  4. **specular** — a soft band of light that drifts across the pane on a slow
 *     loop, plus a fixed top sheen. The drift is what makes the surface read as
 *     liquid rather than as frosted plastic.
 *
 * Everything is drawn with brushes, so there is no offscreen buffer, no blur
 * pass and no extra dependency: it costs the same as the flat plate it replaces.
 */
private const val LENS = 1.35f

@Composable
fun Modifier.glassPanel(look: PanelLook): Modifier {
    val field = LocalAuraField.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val dark = look.fill.luminance() < 0.5f
    // One shared clock from ToolkitTheme: no per-pane transition is created
    // here, so twenty glass cards cost one animation instead of twenty. The
    // pane registers itself so the theme starts that clock only when at least
    // one glass pane is on screen. The State is read inside the draw lambda
    // below, which invalidates drawing only, not the card or the screen.
    val drift = LocalGlassDrift.current
    DisposableEffect(drift) {
        drift.users += 1
        onDispose { drift.users -= 1 }
    }

    return this
        .onGloballyPositioned { coordinates ->
            origin = coordinates.positionInRoot()
        }
        .drawWithCache {
            val outline = look.shape.createOutline(size, layoutDirection, this)
            val clip = Path().apply { addOutline(outline) }
            val paneCenter = Offset(origin.x + size.width / 2f, origin.y + size.height / 2f)

            // The aura, as seen through this pane: same glows, magnified about
            // the pane's own centre. A glow whose centre lies exactly behind the
            // pane therefore stays put and simply swells, which is what a lens
            // does to a light source directly behind it.
            val refracted = field?.glows.orEmpty().filter { it.radius > 0f }.map { glow ->
                val bent = paneCenter + (glow.center - paneCenter) * LENS
                AuraGlow(
                    center = bent - origin,
                    radius = (glow.radius * LENS).coerceAtLeast(1f),
                    color = glow.color,
                )
            }
            // A second, wider and fainter pass of the same glow. This is the
            // blur, drawn honestly: a radial gradient has no edge of its own, so
            // two of them together read as an out-of-focus light rather than as
            // a printed circle. No offscreen buffer, no dependency.
            val bloom = refracted.map { glow ->
                AuraGlow(
                    center = glow.center,
                    radius = glow.radius * 1.45f,
                    color = glow.color.copy(alpha = glow.color.alpha * 0.45f),
                )
            }
            val rim = Brush.linearGradient(
                colors = BrandSweep.map { it.copy(alpha = 0.22f) } +
                    listOf(Color.White.copy(alpha = if (dark) 0.18f else 0.35f)),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val sheen = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (dark) 0.12f else 0.30f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = if (dark) 0.18f else 0.06f),
                ),
                startY = 0f,
                endY = size.height,
            )
            val innerShadow = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = if (dark) 0.16f else 0.05f),
                ),
                startY = size.height * 0.72f,
                endY = size.height,
            )

            onDrawWithContent {
                clipPath(clip) {
                    drawRect(look.fill)
                    bloom.forEach { glow ->
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(glow.color, Color.Transparent),
                                center = glow.center,
                                radius = glow.radius.coerceAtLeast(1f),
                            ),
                        )
                    }
                    refracted.forEach { glow ->
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(glow.color, Color.Transparent),
                                center = glow.center,
                                radius = glow.radius.coerceAtLeast(1f),
                            ),
                        )
                    }
                    // The legibility layer. Light behind a pane lifts dark text,
                    // so a faint white wash keeps captions readable over a coral
                    // glow; dark glass gets the opposite wash.
                    drawRect(
                        if (dark) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.12f),
                    )
                    drawRect(sheen)
                    drawRect(innerShadow)

                    // The specular band travels the full width and a third
                    // again, so it enters and leaves instead of reversing
                    // mid-pane (which reads as a wobble, not as light).
                    val x = -0.35f + 1.7f * drift.position.value
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (dark) 0.08f else 0.14f),
                                Color.Transparent,
                            ),
                            start = Offset(size.width * (x - 0.30f), 0f),
                            end = Offset(size.width * (x + 0.30f), size.height),
                        ),
                    )
                }
                // A bevelled edge: a soft shadow line, then the lit rim, then a
                // short top highlight. Three thin strokes and the surface reads
                // as a thick piece of glass rather than as a sticker.
                drawPath(
                    clip,
                    color = if (dark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        Color.Black.copy(alpha = 0.10f)
                    },
                    style = Stroke(width = 2.4f.dp.toPx()),
                )
                drawPath(clip, brush = rim, style = Stroke(width = 1.2f.dp.toPx()))
                if (size.width > 48.dp.toPx()) {
                    drawLine(
                        color = Color.White.copy(alpha = if (dark) 0.24f else 0.62f),
                        start = Offset(20.dp.toPx(), 1.2f.dp.toPx()),
                        end = Offset(size.width - 20.dp.toPx(), 1.2f.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                drawContent()
            }
        }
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

/** Traffic-light colour for a catalog risk level, contrast-checked in both modes. */
@Composable
fun riskColor(risk: Risk): Color = SemanticColors.risk(risk, isDarkScheme())

/** Colour for the "applied / not applied / unknown" marker. */
@Composable
fun stateColor(applied: Boolean?): Color = SemanticColors.state(applied, isDarkScheme())

/** Colour for a curated-index access label (`NO-ROOT`, `ADB`, `SHIZUKU`, `ROOT`). */
@Composable
fun accessColor(access: String): Color = SemanticColors.access(access, isDarkScheme())

/** General state colours, for the screens that need one outside a badge. */
@Composable
fun okColor(): Color = SemanticColors.ok(isDarkScheme())

@Composable
fun neutralColor(): Color = SemanticColors.neutral(isDarkScheme())
