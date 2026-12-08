package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import java.util.Locale

/**
 * A frame-rate lock: peak and minimum refresh rate pinned to the same value.
 *
 * The catalog's `force-max-refresh-rate` does this at the panel maximum, which
 * is a different thing from choosing a rate. Pinning both keys to 60 Hz is how
 * you *cap* a 120 Hz panel to save battery; pinning them to 90 is what stops a
 * variable-rate display from dropping a game to 60 mid-fight. One tweak, one
 * integer, and the engine's inverse restores whatever the phone had — including
 * "the key did not exist", which some OriginOS builds genuinely ship.
 *
 * Both keys live in the `system` namespace, so this needs no Shizuku: the
 * "modify system settings" grant is enough, exactly like the catalog entry.
 */
object FrameLock {

    /** Journal id for the lock. One entry at a time: a new lock replaces it. */
    const val TWEAK_ID = "frame-rate-lock"

    /** The rate the "force maximum" catalog entry writes; revoked when locking. */
    const val MAX_TWEAK_ID = "force-max-refresh-rate"

    /** Offered rates, in the order the picker shows them. */
    val CHOICES = listOf(60, 90, 120, 144, 165)

    /** `120 Hz locked` / `nothing pinned`. */
    fun label(hz: Int?): String = if (hz == null || hz <= 0) "Not locked" else "$hz Hz"

    /** One sentence for the row's caption. */
    fun describe(hz: Int?): String = when {
        hz == null || hz <= 0 -> "The display keeps following the system's own policy."
        hz <= 60 -> "Capped at $hz Hz. Steady and cheap, at the cost of smoothness."
        else -> "Pinned at $hz Hz. No drops to a lower rate, at the cost of battery."
    }

    /**
     * The tweak for one choice.
     *
     * `revert` is deliberately empty: the engine reads both keys before writing
     * and journals their previous values, which is what makes this reversible
     * to a state nobody wrote down.
     */
    fun tweakFor(hz: Int): Tweak {
        val value = String.format(Locale.US, "%.1f", hz.toFloat())
        return Tweak(
            id = TWEAK_ID,
            name = "Frame rate locked at $hz Hz",
            category = "display",
            summary = "Pins peak_refresh_rate and min_refresh_rate to $hz Hz.",
            details = "Both keys are written, so the panel cannot climb above $hz Hz or " +
                "drop below it. Revert restores the values the device had before the lock, " +
                "including a key that did not exist.",
            risk = Risk.LOW,
            requires = Requirement.SETTINGS,
            verified = true,
            declaredOneShot = false,
            originOs = listOf("originos2", "originos3", "originos4", "originos5", "originos6"),
            actions = listOf("peak_refresh_rate", "min_refresh_rate").map { key ->
                Action(
                    "settings_put",
                    mapOf("ns" to "system", "key" to key, "value" to value),
                )
            },
            revert = emptyList(),
            verify = emptyList(),
        )
    }
}
