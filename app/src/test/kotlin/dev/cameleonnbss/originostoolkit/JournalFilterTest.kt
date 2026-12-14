package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.JournalActionFilter
import dev.cameleonnbss.originostoolkit.core.JournalFilterState
import dev.cameleonnbss.originostoolkit.core.JournalPeriod
import dev.cameleonnbss.originostoolkit.core.JournalSearch
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalFilterTest {

    private val now = LocalDateTime.parse("2026-12-16T12:00:00")

    private fun row(id: String, name: String, kind: ModificationKind, at: String) = Modification(
        id = id,
        tweakId = id,
        tweakName = name,
        kind = kind,
        at = at,
        oldValue = "0",
        newValue = "1",
    )

    private val rows = listOf(
        row("today", "Réglages système", ModificationKind.APPLY, "2026-12-16T09:00:00"),
        row("week", "Veille", ModificationKind.REVERT, "2026-12-14T10:00:00"),
        row("last", "NFC", ModificationKind.UNDO, "2026-12-07T10:00:00"),
        row("old", "NFC", ModificationKind.APPLY, "2026-11-01T10:00:00"),
    )

    private fun ids(filter: JournalFilterState) =
        JournalSearch.filter(rows, filter, now).map { it.id }

    @Test
    fun `today keeps only today`() {
        assertEquals(
            listOf("today"),
            ids(JournalFilterState(period = JournalPeriod.TODAY)),
        )
    }

    @Test
    fun `this week starts on Monday and stops on Sunday`() {
        assertEquals(
            listOf("today", "week"),
            ids(JournalFilterState(period = JournalPeriod.WEEK)),
        )
    }

    @Test
    fun `every period returns every row`() {
        assertEquals(
            listOf("today", "week", "last", "old"),
            ids(JournalFilterState(period = JournalPeriod.ALL)),
        )
    }

    @Test
    fun `the three action filters are disjoint`() {
        assertEquals(
            listOf("today", "old"),
            ids(JournalFilterState(action = JournalActionFilter.APPLIED)),
        )
        assertEquals(
            listOf("week"),
            ids(JournalFilterState(action = JournalActionFilter.REVERTED)),
        )
        assertEquals(
            listOf("last"),
            ids(JournalFilterState(action = JournalActionFilter.UNDONE)),
        )
    }

    @Test
    fun `a search without accents finds an accented name`() {
        assertEquals(
            listOf("today"),
            ids(JournalFilterState(query = "reglages")),
        )
        assertEquals(
            listOf("today"),
            ids(JournalFilterState(query = "RÉGLAGES")),
        )
        assertEquals(
            listOf("last", "old"),
            ids(JournalFilterState(query = "nfc")),
        )
    }

    @Test
    fun `a period and a query combine`() {
        assertEquals(
            listOf("week"),
            ids(JournalFilterState(query = "veille", period = JournalPeriod.WEEK)),
        )
    }
}
