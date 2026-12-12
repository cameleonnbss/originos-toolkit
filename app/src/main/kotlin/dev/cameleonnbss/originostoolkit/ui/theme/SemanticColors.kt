package dev.cameleonnbss.originostoolkit.ui.theme

import androidx.compose.ui.graphics.Color
import dev.cameleonnbss.originostoolkit.core.model.Risk

/**
 * The few colours that mean something, in both modes.
 *
 * A badge is 10sp text tinted with its own colour, so the old values — a
 * mid-green, a pale amber, a soft grey — failed the 4.5:1 text contrast rule on
 * a light card while looking fine in a screenshot. These pairs are chosen for
 * the tinted background they actually sit on (14% of themselves over the
 * panel), not for a white sheet of paper, and `ThemeContrastTest` pins every
 * one of them.
 */
internal object SemanticColors {

    private val OkLight = Color(0xFF146C43)
    private val OkDark = Color(0xFF6EDB9E)

    private val WarningLight = Color(0xFF7A4A00)
    private val WarningDark = Color(0xFFFFC76B)

    private val DangerLight = Color(0xFFA3261E)
    private val DangerDark = Color(0xFFFF8A80)

    private val InfoLight = Color(0xFF0B5FA5)
    private val InfoDark = Color(0xFF7CC4FF)

    private val AltLight = Color(0xFF5B3DBD)
    private val AltDark = Color(0xFFC9B3FF)

    private val NeutralLight = Color(0xFF4F5661)
    private val NeutralDark = Color(0xFFB9C2CC)

    fun ok(dark: Boolean): Color = if (dark) OkDark else OkLight

    fun warning(dark: Boolean): Color = if (dark) WarningDark else WarningLight

    fun danger(dark: Boolean): Color = if (dark) DangerDark else DangerLight

    fun info(dark: Boolean): Color = if (dark) InfoDark else InfoLight

    fun alt(dark: Boolean): Color = if (dark) AltDark else AltLight

    fun neutral(dark: Boolean): Color = if (dark) NeutralDark else NeutralLight

    fun risk(risk: Risk, dark: Boolean): Color = when (risk) {
        Risk.LOW -> ok(dark)
        Risk.MEDIUM -> warning(dark)
        Risk.HIGH -> danger(dark)
    }

    /** The access labels in the curated index, as opposed to an [AccessLevel]. */
    fun access(access: String, dark: Boolean): Color = when (access.lowercase()) {
        "no-root" -> ok(dark)
        "adb" -> info(dark)
        "shizuku" -> alt(dark)
        "root" -> danger(dark)
        else -> neutral(dark)
    }

    fun state(applied: Boolean?, dark: Boolean): Color = when (applied) {
        true -> ok(dark)
        false -> neutral(dark)
        null -> warning(dark)
    }
}
