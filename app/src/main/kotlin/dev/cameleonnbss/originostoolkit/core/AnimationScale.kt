package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.provider.Settings
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import java.util.Locale

/**
 * The three `global` animation scales, and the picker that writes them.
 *
 * Android keeps them seven taps deep in developer options, and OriginOS does
 * not surface them anywhere else — which is why the catalog only had two fixed
 * values (0.5× and off). This fills in the rest of the range without adding a
 * second way to change the device: a choice is built as an ordinary [Tweak] at
 * apply time, so it goes through the same probe → journal → write path, and its
 * inverse restores whatever the phone had before — including "the key did not
 * exist", which some builds genuinely ship.
 *
 * Nothing here touches the `system` namespace, so it needs Shizuku: the three
 * keys live in `global`, which only the shell user may write.
 */
object AnimationScale {

    /** Journal id for the picker's own entry. */
    const val TWEAK_ID = "animation-speed"

    /**
     * The catalog's fixed entries. Applying one of those after a custom value
     * would journal the custom value as if it were the original, so the picker
     * reverts them first.
     */
    val CATALOG_IDS = listOf("animation-speed-fast", "animation-speed-off")

    /** Every selectable value, in the order the slider steps through them. */
    val CHOICES = listOf(0f, 0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f)

    /** The largest value the picker offers. */
    const val MAX = 1.5f

    private val KEYS = listOf(
        "window_animation_scale",
        "transition_animation_scale",
        "animator_duration_scale",
    )

    /** A short label, in the words Android's own developer options use. */
    fun label(scale: Float): String = when {
        scale <= 0f -> "Off (0×)"
        else -> "${format(scale)}×"
    }

    /** One sentence describing what a choice does, for the row's caption. */
    fun describe(scale: Float): String = when {
        scale <= 0f -> "No window, transition or animator animation at all."
        scale < 1f -> "Everything animates faster. Snappier, with less polish."
        scale > 1f -> "Everything animates slower. Easier to follow, never faster."
        else -> "Android's default speed."
    }

    /**
     * `0.5` rather than `0.50`: the shell stores the string verbatim, so the
     * preview and `settings get` should read the same as what the system's own
     * developer options would have written.
     */
    fun format(scale: Float): String {
        val text = String.format(Locale.US, "%.2f", scale)
        return text.trimEnd('0').let { if (it.endsWith('.')) "${it}0" else it }
    }

    /** The value in use right now, or `null` when the device would not say. */
    fun read(context: Context): Float? = runCatching {
        Settings.Global.getFloat(context.contentResolver, KEYS.first())
    }.getOrNull()?.takeIf { it.isFinite() && it >= 0f }

    /**
     * The tweak for one choice.
     *
     * `revert` is left empty on purpose: the engine derives the inverse by
     * reading all three keys first, which is exactly what makes this reversible
     * to a value nobody wrote down.
     */
    fun tweakFor(scale: Float): Tweak {
        val value = format(scale)
        return Tweak(
            id = TWEAK_ID,
            name = "Animation speed ${label(scale)}",
            category = "display",
            summary = "Sets every animation scale to $value×.",
            details = "Writes window_animation_scale, transition_animation_scale and " +
                "animator_duration_scale at once. This does not make the phone faster, it " +
                "makes it feel faster — and a few OEM transitions look clipped below 1×.",
            risk = if (scale <= 0f) Risk.MEDIUM else Risk.LOW,
            requires = Requirement.SHIZUKU,
            verified = true,
            declaredOneShot = false,
            originOs = listOf("originos4", "originos5", "originos6"),
            actions = KEYS.map { key ->
                Action(
                    "settings_put",
                    mapOf("ns" to "global", "key" to key, "value" to value),
                )
            },
            revert = emptyList(),
            verify = emptyList(),
        )
    }
}
