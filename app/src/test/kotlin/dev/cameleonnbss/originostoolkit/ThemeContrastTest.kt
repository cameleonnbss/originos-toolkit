package dev.cameleonnbss.originostoolkit

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.ui.theme.BrandCoral
import dev.cameleonnbss.originostoolkit.ui.theme.BrandSweep
import dev.cameleonnbss.originostoolkit.ui.theme.BrandViolet
import dev.cameleonnbss.originostoolkit.ui.theme.DarkColors
import dev.cameleonnbss.originostoolkit.ui.theme.ExpressiveDark
import dev.cameleonnbss.originostoolkit.ui.theme.ExpressiveLight
import dev.cameleonnbss.originostoolkit.ui.theme.GlassDark
import dev.cameleonnbss.originostoolkit.ui.theme.GlassLight
import dev.cameleonnbss.originostoolkit.ui.theme.GlassPane
import dev.cameleonnbss.originostoolkit.ui.theme.LightColors
import dev.cameleonnbss.originostoolkit.ui.theme.SemanticColors
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Pins WCAG AA contrast for every pair of roles the app puts text on.
 *
 * Colour is the part of a theme a screenshot review misses: a mid-green badge
 * looks deliberate until you measure it at 3.2:1 on a light card. These are
 * plain JVM tests, so they run on every build and not only when someone has the
 * energy to sample a screenshot by hand.
 *
 * AA is 4.5:1 for normal text. The only 3:1 assertions are for non-text roles
 * (outlines and dividers), which is what the same rule asks of them.
 */
class ThemeContrastTest {

    private data class Look(
        val name: String,
        val scheme: ColorScheme,
        val dark: Boolean,
        val style: ThemeStyle,
    )

    private val looks = listOf(
        Look("OriginOS light", LightColors, false, ThemeStyle.ORIGIN),
        Look("OriginOS dark", DarkColors, true, ThemeStyle.ORIGIN),
        Look("Expressive light", ExpressiveLight, false, ThemeStyle.EXPRESSIVE),
        Look("Expressive dark", ExpressiveDark, true, ThemeStyle.EXPRESSIVE),
        Look("Liquid Glass light", GlassLight, false, ThemeStyle.GLASS),
        Look("Liquid Glass dark", GlassDark, true, ThemeStyle.GLASS),
    )

    private fun contrast(foreground: Color, background: Color): Double {
        val a = foreground.luminance().toDouble()
        val b = background.luminance().toDouble()
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    /** Puts [fill] at [alpha] over an opaque [backdrop], as a pane does. */
    private fun composite(fill: Color, alpha: Float, backdrop: Color): Color = Color(
        red = fill.red * alpha + backdrop.red * (1f - alpha),
        green = fill.green * alpha + backdrop.green * (1f - alpha),
        blue = fill.blue * alpha + backdrop.blue * (1f - alpha),
        alpha = 1f,
    )

    private fun requireText(label: String, foreground: Color, background: Color) {
        val ratio = contrast(foreground, background)
        assertTrue(
            "$label: %.2f:1 is below the 4.5:1 text minimum".format(Locale.US, ratio),
            ratio >= 4.5,
        )
    }

    private fun requireGraphic(label: String, foreground: Color, background: Color) {
        val ratio = contrast(foreground, background)
        assertTrue(
            "$label: %.2f:1 is below the 3:1 graphic minimum".format(Locale.US, ratio),
            ratio >= 3.0,
        )
    }

    @Test
    fun bodyTextAndControlsMeetAaInEveryLook() {
        looks.forEach { look ->
            val s = look.scheme
            requireText("${look.name} body on background", s.onBackground, s.background)
            requireText("${look.name} body on surface", s.onSurface, s.surface)
            requireText("${look.name} body on low container", s.onSurface, s.surfaceContainerLow)
            requireText("${look.name} body on container", s.onSurface, s.surfaceContainer)
            requireText("${look.name} body on high container", s.onSurface, s.surfaceContainerHigh)
            requireText(
                "${look.name} body on highest container",
                s.onSurface,
                s.surfaceContainerHighest,
            )

            requireText("${look.name} caption on surface", s.onSurfaceVariant, s.surface)
            requireText(
                "${look.name} caption on low container",
                s.onSurfaceVariant,
                s.surfaceContainerLow,
            )
            requireText(
                "${look.name} caption on high container",
                s.onSurfaceVariant,
                s.surfaceContainerHigh,
            )
            requireText(
                "${look.name} caption on highest container",
                s.onSurfaceVariant,
                s.surfaceContainerHighest,
            )

            requireText("${look.name} on primary", s.onPrimary, s.primary)
            requireText(
                "${look.name} on primary container",
                s.onPrimaryContainer,
                s.primaryContainer,
            )
            requireText("${look.name} on secondary", s.onSecondary, s.secondary)
            requireText(
                "${look.name} on secondary container",
                s.onSecondaryContainer,
                s.secondaryContainer,
            )
            requireText("${look.name} on tertiary", s.onTertiary, s.tertiary)
            requireText(
                "${look.name} on tertiary container",
                s.onTertiaryContainer,
                s.tertiaryContainer,
            )
            requireText("${look.name} on error", s.onError, s.error)
            requireText(
                "${look.name} on error container",
                s.onErrorContainer,
                s.errorContainer,
            )
            // Error text is drawn straight on a card in several rows.
            requireText("${look.name} error text on surface", s.error, s.surface)

            // The outline is the only boundary of a text field or an outlined
            // button. Dividers (outlineVariant) are decorative and stay faint.
            requireGraphic("${look.name} outline on surface", s.outline, s.surface)
        }
    }

    /**
     * A field is not always on a card: the search bar sits directly on the aura,
     * where a glow is at its strongest. Testing `outline` only against `surface`
     * let four borders pass at 2.4–2.9:1 on the screen the user actually sees.
     */
    @Test
    fun controlsAndCaptionsStayReadableOverTheAura() {
        looks.forEach { look ->
            val s = look.scheme
            val glows = when (look.style) {
                ThemeStyle.ORIGIN -> listOf(
                    BrandCoral to if (look.dark) 0.20f else 0.13f,
                    BrandViolet to if (look.dark) 0.18f else 0.10f,
                )
                ThemeStyle.EXPRESSIVE -> listOf(
                    BrandCoral to if (look.dark) 0.28f else 0.20f,
                    BrandViolet to if (look.dark) 0.28f else 0.18f,
                    Color(0xFFFFC24B) to if (look.dark) 0.14f else 0.12f,
                )
                ThemeStyle.GLASS -> listOf(
                    Color(0xFF7CC4FF) to if (look.dark) 0.22f else 0.30f,
                    Color(0xFFB79BFF) to if (look.dark) 0.20f else 0.24f,
                    Color.White to if (look.dark) 0.06f else 0.30f,
                )
            }
            glows.forEach { (glow, alpha) ->
                val backdrop = composite(glow, alpha, s.background)
                requireGraphic("${look.name} field border over ${glow.hex()}", s.outline, backdrop)
                requireText(
                    "${look.name} caption over ${glow.hex()}",
                    s.onSurfaceVariant,
                    backdrop,
                )
            }
            // The inactive favourite star and the quick-tile glyph are icons on
            // a card, not text: 3:1 is the floor, and they clear it by a margin.
            requireGraphic(
                "${look.name} inactive star on surface",
                s.onSurfaceVariant,
                s.surface,
            )
        }
    }

    @Test
    fun glassTextStaysReadableOverEveryBackdrop() {
        val backdrops = buildList {
            addAll(BrandSweep)
            add(Color.White)
            add(Color.Black)
            // The two glow ends at the strength the aura actually paints them.
            add(composite(BrandSweep[1], 0.30f, Color.White))
            add(composite(BrandSweep[3], 0.30f, Color.Black))
        }
        val panes = listOf(
            "Liquid Glass light fill" to Triple(GlassLight, GlassPane.FILL_LIGHT, false),
            "Liquid Glass light elevated" to Triple(GlassLight, GlassPane.ELEVATED_LIGHT, false),
            "Liquid Glass dark fill" to Triple(GlassDark, GlassPane.FILL_DARK, true),
            "Liquid Glass dark elevated" to Triple(GlassDark, GlassPane.ELEVATED_DARK, true),
        )
        panes.forEach { (name, pane) ->
            val (scheme, alpha, _) = pane
            backdrops.forEach { backdrop ->
                val fill = composite(scheme.surface, alpha, backdrop)
                requireText(
                    "$name body over ${backdrop.hex()}",
                    scheme.onSurface,
                    fill,
                )
                requireText(
                    "$name caption over ${backdrop.hex()}",
                    scheme.onSurfaceVariant,
                    fill,
                )
            }
        }
    }

    @Test
    fun semanticBadgesPassInEveryLook() {
        val badgeColours = listOf(
            "risk low" to Risk.LOW,
            "risk medium" to Risk.MEDIUM,
            "risk high" to Risk.HIGH,
        )
        val allColours = buildList {
            addAll(badgeColours.map { (label, risk) -> label to { dark: Boolean -> SemanticColors.risk(risk, dark) } })
            listOf("no-root", "adb", "shizuku", "root", "other").forEach { access ->
                add(
                    "access $access" to { dark: Boolean -> SemanticColors.access(access, dark) },
                )
            }
            add("applied" to { dark: Boolean -> SemanticColors.state(true, dark) })
            add("not applied" to { dark: Boolean -> SemanticColors.state(false, dark) })
            add("unknown" to { dark: Boolean -> SemanticColors.state(null, dark) })
        }

        looks.forEach { look ->
            val scheme = look.scheme
            val dark = look.dark
            allColours.forEach { (label, colour) ->
                val ink = colour(dark)
                // A badge is its own colour at 14% over the card.
                val tint = composite(ink, 0.14f, scheme.surface)
                requireText("${look.name}: $label badge", ink, tint)
                requireText("${look.name}: $label text on surface", ink, scheme.surface)
            }
            // Status badges also use the accent for "applied".
            val accentTint = composite(scheme.primary, 0.14f, scheme.surface)
            requireText("${look.name}: primary badge", scheme.primary, accentTint)
        }
    }

    private fun Color.hex(): String =
        "#%02X%02X%02X".format(
            Locale.US,
            (red * 255f).toInt(),
            (green * 255f).toInt(),
            (blue * 255f).toInt(),
        )
}
