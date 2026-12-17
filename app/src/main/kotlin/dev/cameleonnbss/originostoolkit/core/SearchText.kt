package dev.cameleonnbss.originostoolkit.core

import java.text.Normalizer
import java.util.Locale

/**
 * Shared form for every free-text search.
 *
 * French labels carry accents (`Réglages`, `Écran`, `Fréquence`) that a user
 * rarely types on a phone keyboard. Decomposing to NFD and dropping the
 * combining marks makes `reglages` match `Réglages`; case and surrounding
 * spaces are ignored too.
 */
object SearchText {

    private val COMBINING_MARKS = Regex("\\p{M}+")

    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .trim()
}
