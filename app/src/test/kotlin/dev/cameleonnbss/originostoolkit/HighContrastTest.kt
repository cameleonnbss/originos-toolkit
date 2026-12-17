package dev.cameleonnbss.originostoolkit

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.cameleonnbss.originostoolkit.ui.theme.BrandSweep
import dev.cameleonnbss.originostoolkit.ui.theme.DarkColors
import dev.cameleonnbss.originostoolkit.ui.theme.ExpressiveDark
import dev.cameleonnbss.originostoolkit.ui.theme.ExpressiveLight
import dev.cameleonnbss.originostoolkit.ui.theme.GlassDark
import dev.cameleonnbss.originostoolkit.ui.theme.GlassLight
import dev.cameleonnbss.originostoolkit.ui.theme.LightColors
import dev.cameleonnbss.originostoolkit.ui.theme.contrastRatio
import dev.cameleonnbss.originostoolkit.ui.theme.highContrastScheme
import dev.cameleonnbss.originostoolkit.ui.theme.readableOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Pins the high-contrast mode at WCAG AAA (7:1) for text, before it ships.
 *
 * Each of the three looks keeps its accent hue, so the switch changes the
 * contrast contract, not the identity. The palette is built by `readableOn`
 * and this test measures the result the same way a contrast checker does.
 */
class HighContrastTest {

    private data class Look(val name: String, val scheme: ColorScheme, val dark: Boolean)

    private val looks = listOf(
        Look("OriginOS light", highContrastScheme(LightColors, false), false),
        Look("OriginOS dark", highContrastScheme(DarkColors, true), true),
        Look("Expressive light", highContrastScheme(ExpressiveLight, false), false),
        Look("Expressive dark", highContrastScheme(ExpressiveDark, true), true),
        Look("Liquid Glass light", highContrastScheme(GlassLight, false), false),
        Look("Liquid Glass dark", highContrastScheme(GlassDark, true), true),
    )

    private fun contrast(foreground: Color, background: Color): Double {
        val a = foreground.luminance().toDouble()
        val b = background.luminance().toDouble()
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun composite(fill: Color, alpha: Float, backdrop: Color): Color = Color(
        red = fill.red * alpha + backdrop.red * (1f - alpha),
        green = fill.green * alpha + backdrop.green * (1f - alpha),
        blue = fill.blue * alpha + backdrop.blue * (1f - alpha),
        alpha = 1f,
    )

    private fun requireText(label: String, foreground: Color, background: Color) {
        val ratio = contrast(foreground, background)
        assertTrue(
            "$label: %.2f:1 is below the 7:1 AAA text minimum".format(Locale.US, ratio),
            ratio >= 7.0,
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
    fun textRolesClearAaaInEveryLookAndMode() {
        looks.forEach { look ->
            val s = look.scheme
            requireText("${look.name} body on background", s.onBackground, s.background)
            requireText("${look.name} body on surface", s.onSurface, s.surface)
            requireText("${look.name} body on low container", s.onSurface, s.surfaceContainerLow)
            requireText("${look.name} body on container", s.onSurface, s.surfaceContainer)
            requireText("${look.name} body on high container", s.onSurface, s.surfaceContainerHigh)
            requireText("${look.name} body on highest container", s.onSurface, s.surfaceContainerHighest)

            requireText("${look.name} caption on surface", s.onSurfaceVariant, s.surface)
            requireText("${look.name} caption on high container", s.onSurfaceVariant, s.surfaceContainerHigh)
            requireText("${look.name} caption on highest container", s.onSurfaceVariant, s.surfaceContainerHighest)
            requireGraphic("${look.name} caption as an icon", s.onSurfaceVariant, s.surface)

            requireText("${look.name} on primary", s.onPrimary, s.primary)
            requireText("${look.name} primary text on surface", s.primary, s.surface)
            requireText("${look.name} primary text on highest container", s.primary, s.surfaceContainerHighest)
            requireText("${look.name} on primary container", s.onPrimaryContainer, s.primaryContainer)
            requireText("${look.name} on secondary", s.onSecondary, s.secondary)
            requireText("${look.name} secondary text on surface", s.secondary, s.surface)
            requireText("${look.name} on secondary container", s.onSecondaryContainer, s.secondaryContainer)
            requireText("${look.name} on tertiary", s.onTertiary, s.tertiary)
            requireText("${look.name} tertiary text on surface", s.tertiary, s.surface)
            requireText("${look.name} on tertiary container", s.onTertiaryContainer, s.tertiaryContainer)
            requireText("${look.name} on error", s.onError, s.error)
            requireText("${look.name} error text on surface", s.error, s.surface)
            requireText("${look.name} on error container", s.onErrorContainer, s.errorContainer)

            // A badge is its own colour at 14% over the card.
            val badgeTint = composite(s.primary, 0.14f, s.surface)
            val badgeRatio = contrast(s.primary, badgeTint)
            assertTrue(
                "${look.name} primary badge: %.2f:1 is below the 4.5:1 minimum".format(Locale.US, badgeRatio),
                badgeRatio >= 4.5,
            )

            // Panels draw a 2 dp border in the ink colour; the outline role is
            // used for text fields and must clear 3:1 like any control boundary.
            requireGraphic("${look.name} outline on surface", s.outline, s.surface)
            assertEquals(
                "${look.name} panel border uses the ink colour",
                s.onSurface,
                s.outline,
            )
        }
    }

    @Test
    fun theThreeLooksKeepDistinctAccentsEvenInHighContrast() {
        val light = looks.filter { !it.dark }
        assertEquals(3, light.map { it.scheme.primary }.distinct().size)
        val dark = looks.filter { it.dark }
        assertEquals(3, dark.map { it.scheme.primary }.distinct().size)
        // Expressive stays warm: its primary is still clearly a light violet.
        assertTrue(dark.first { it.name.startsWith("Expressive") }.scheme.primary.red > 0.7f)
        assertTrue(BrandSweep.isNotEmpty())
    }

    @Test
    fun pagesAndCardsArePureWhiteOrBlack() {
        looks.forEach { look ->
            val s = look.scheme
            val expected = if (look.dark) Color.Black else Color.White
            assertEquals("${look.name} background", expected, s.background)
            assertEquals("${look.name} surface", expected, s.surface)
            assertEquals("${look.name} body ink", if (look.dark) Color.White else Color.Black, s.onSurface)
        }
    }

    @Test
    fun readableOnOnlyMovesAColourAsFarAsNeeded() {
        // Already readable: returned unchanged.
        assertEquals(Color.Black, readableOn(Color.Black, Color.White))
        // Too light for a white page: darkened until it clears 7:1.
        val moved = readableOn(Color(0xFF777777), Color.White)
        assertTrue(contrastRatio(moved, Color.White) >= 7.0)
        assertTrue(moved.red < 0.5f)
        // Too dark for a black page: lightened until it clears 7:1.
        val lifted = readableOn(Color(0xFF202020), Color.Black)
        assertTrue(contrastRatio(lifted, Color.Black) >= 7.0)
        assertTrue(lifted.red > 0.5f)
        // Saturated hues keep their direction: red stays red.
        val red = readableOn(Color(0xFFFF0000), Color.White)
        assertTrue(red.red > red.green && red.red > red.blue)
    }
}
