package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.AwesomeEntry
import dev.cameleonnbss.originostoolkit.core.model.AwesomeSection

/**
 * The Discover index: search plus the no-root filter.
 *
 * Kept pure so the matching rules run in the JVM suite without Android. A
 * query matches the visible fields of an entry (name, description, repo, URL,
 * access badge and tags) or the section that holds it; a matching section
 * shows all of its allowed entries. Sections left with nothing disappear so
 * the screen never shows an empty heading.
 */
object AwesomeFilter {

    fun total(sections: List<AwesomeSection>): Int =
        sections.sumOf { section -> section.entries.size }

    fun filter(
        sections: List<AwesomeSection>,
        query: String,
        noRootOnly: Boolean,
    ): List<AwesomeSection> {
        val needle = SearchText.normalize(query)
        return sections.mapNotNull { section ->
            val allowed = section.entries.filter { entry ->
                !noRootOnly || entry.access != "root"
            }
            if (allowed.isEmpty()) return@mapNotNull null
            if (needle.isEmpty()) return@mapNotNull section.copy(entries = allowed)

            val sectionMatches = SearchText.normalize(section.name).contains(needle) ||
                SearchText.normalize(section.blurb).contains(needle)
            val matched = if (sectionMatches) {
                allowed
            } else {
                allowed.filter { entry -> matches(entry, needle) }
            }
            if (matched.isEmpty()) null else section.copy(entries = matched)
        }
    }

    private fun matches(entry: AwesomeEntry, needle: String): Boolean =
        SearchText.normalize(entry.name).contains(needle) ||
            SearchText.normalize(entry.description).contains(needle) ||
            SearchText.normalize(entry.repo).contains(needle) ||
            SearchText.normalize(entry.url).contains(needle) ||
            SearchText.normalize(entry.access).contains(needle) ||
            entry.tags.any { tag -> SearchText.normalize(tag).contains(needle) }
}
