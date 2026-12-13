package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Tweak
import java.text.Normalizer
import java.util.Locale

/**
 * The tweak search, without Android.
 *
 * A French user types `frequence`; the catalog says `Fréquence`. A plain
 * `contains` misses it, which is why the old field felt broken in exactly the
 * language this app ships. Normalising to NFD and dropping the combining marks
 * makes the two forms equal. Case and surrounding spaces are ignored too.
 */
object TweakSearch {

    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .trim()

    fun matches(tweak: Tweak, query: String): Boolean {
        val needle = normalize(query)
        if (needle.isEmpty()) return true
        return FIELDS.any { field ->
            normalize(field(tweak)).contains(needle)
        }
    }

    fun filter(tweaks: List<Tweak>, query: String): List<Tweak> {
        val needle = normalize(query)
        if (needle.isEmpty()) return tweaks
        return tweaks.filter { matches(it, needle) }
    }

    private val COMBINING_MARKS = Regex("\\p{M}+")

    /** Name and description first; the id and details are useful for power users. */
    private val FIELDS: List<(Tweak) -> String> = listOf(
        { it.name },
        { it.summary },
        { it.details },
        { it.id },
    )
}
