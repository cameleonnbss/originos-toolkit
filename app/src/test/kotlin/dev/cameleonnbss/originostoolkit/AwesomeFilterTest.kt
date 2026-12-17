package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AwesomeFilter
import dev.cameleonnbss.originostoolkit.core.model.AwesomeEntry
import dev.cameleonnbss.originostoolkit.core.model.AwesomeSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Discover search: every visible field and section heading, plus no-root. */
class AwesomeFilterTest {

    private fun entry(
        name: String,
        access: String,
        description: String = "",
        repo: String = "",
        url: String = "",
        tags: List<String> = emptyList(),
    ) = AwesomeEntry(
        name = name,
        repo = repo,
        url = url,
        access = access,
        description = description,
        tags = tags,
    )

    private val sections = listOf(
        AwesomeSection(
            id = "shizuku",
            name = "Shizuku ecosystem",
            blurb = "Tools driven by the shell helper",
            entries = listOf(
                entry(
                    name = "Shizuku Runner",
                    access = "shizuku",
                    description = "Runs privileged commands",
                    repo = "example/shizuku-runner",
                    url = "https://github.com/example/shizuku-runner",
                    tags = listOf("shell"),
                ),
                entry(
                    name = "Canta",
                    access = "shizuku",
                    description = "Debloat without root",
                    repo = "example/canta",
                ),
            ),
        ),
        AwesomeSection(
            id = "firmware",
            name = "Firmware",
            blurb = "Drivers and optimisers",
            entries = listOf(
                entry(
                    name = "Root Optimizer",
                    access = "root",
                    description = "Tweaks the kernel",
                    repo = "example/root-optimizer",
                ),
            ),
        ),
        AwesomeSection(
            id = "adb",
            name = "ADB tools",
            blurb = "Work from a computer",
            entries = listOf(
                entry(
                    name = "ADB AppControl",
                    access = "adb",
                    description = "Graphical package manager",
                    repo = "example/appcontrol",
                ),
            ),
        ),
    )

    private fun names(query: String, noRootOnly: Boolean = false) =
        AwesomeFilter.filter(sections, query, noRootOnly)
            .flatMap { section -> section.entries }
            .map { entry -> entry.name }

    @Test
    fun aQueryMatchesEntryFieldsAndKeepsSectionOrder() {
        assertEquals(listOf("Shizuku Runner"), names("shizuku runner"))
        assertEquals(listOf("Canta"), names("WITHOUT ROOT"))
        assertEquals(listOf("ADB AppControl"), names("appcontrol"))
        assertEquals(listOf("Shizuku Runner"), names("example/shizuku"))
        assertEquals(listOf("ADB AppControl"), names("adb"))
        assertEquals(listOf("Shizuku Runner"), names("privileged"))
        assertTrue(names("introuvable").isEmpty())
    }

    @Test
    fun aSectionHeadingShowsEveryAllowedEntryInThatSection() {
        assertEquals(
            listOf("Shizuku Runner", "Canta"),
            names("ecosystem"),
        )
        assertEquals(
            listOf("Shizuku Runner", "Canta"),
            names("shell helper"),
        )
    }

    @Test
    fun noRootOnlyDropsRootEntriesAndEmptySections() {
        val filtered = AwesomeFilter.filter(sections, "", noRootOnly = true)

        assertEquals(listOf("shizuku", "adb"), filtered.map { it.id })
        assertEquals(
            listOf("Shizuku Runner", "Canta", "ADB AppControl"),
            filtered.flatMap { section -> section.entries }.map { it.name },
        )

        val empty = AwesomeFilter.filter(sections, "optimizer", noRootOnly = true)
        assertTrue(empty.isEmpty())
    }

    @Test
    fun totalCountsEveryEntryBeforeFilters() {
        assertEquals(4, AwesomeFilter.total(sections))
        assertEquals(0, AwesomeFilter.total(emptyList()))
    }
    @Test
    fun aQueryWithoutAccentsMatchesAccentedSectionAndEntryFields() {
        val accented = listOf(
            AwesomeSection(
                id = "fr",
                name = "Fréquence et affichage",
                blurb = "Réglages système",
                entries = listOf(
                    entry(
                        name = "Économiseur d'écran",
                        access = "no-root",
                        description = "Réduit la fréquence",
                        tags = listOf("écran"),
                    ),
                ),
            ),
        )
        fun found(query: String) = AwesomeFilter.filter(accented, query, noRootOnly = false)
            .flatMap { section -> section.entries }
            .map { entry -> entry.name }

        assertEquals(listOf("Économiseur d'écran"), found("economiseur"))
        assertEquals(listOf("Économiseur d'écran"), found("ECRAN"))
        assertEquals(listOf("Économiseur d'écran"), found("frequence"))
        assertEquals(listOf("Économiseur d'écran"), found("reglages"))
    }

}
