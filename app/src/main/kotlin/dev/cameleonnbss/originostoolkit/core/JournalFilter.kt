package dev.cameleonnbss.originostoolkit.core

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** The three periods the History screen offers. */
enum class JournalPeriod {
    TODAY,
    WEEK,
    ALL;

    companion object {
        fun fromName(name: String?): JournalPeriod =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}

/** Applied, removed and undone are the three actions the History screen filters. */
enum class JournalActionFilter {
    ALL,
    APPLIED,
    REVERTED,
    UNDONE;

    companion object {
        fun fromName(name: String?): JournalActionFilter =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}

data class JournalFilterState(
    val query: String = "",
    val period: JournalPeriod = JournalPeriod.ALL,
    val action: JournalActionFilter = JournalActionFilter.ALL,
) {
    val active: Boolean get() = query.isNotBlank() || period != JournalPeriod.ALL ||
        action != JournalActionFilter.ALL
}

/**
 * Search and filter over the append-only modification log.
 *
 * Name search ignores case and accents: typing `annul` must find "Annulé", and
 * typing `reglages` must find "Réglages". Period filters use the local clock,
 * injectable so the tests do not depend on the day they run.
 */
object JournalSearch {

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    fun matches(entry: Modification, filter: JournalFilterState, now: LocalDateTime = LocalDateTime.now()): Boolean {
        if (!matchesAction(entry.kind, filter.action)) return false
        if (!matchesPeriod(entry.at, filter.period, now.toLocalDate())) return false
        val query = normalise(filter.query.trim())
        if (query.isEmpty()) return true
        return normalise(entry.tweakName).contains(query)
    }

    fun filter(
        entries: List<Modification>,
        filter: JournalFilterState,
        now: LocalDateTime = LocalDateTime.now(),
    ): List<Modification> = entries.filter { matches(it, filter, now) }

    /** Case- and accent-insensitive form used by both sides of the comparison. */
    fun normalise(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
    }

    private fun matchesAction(kind: ModificationKind, filter: JournalActionFilter): Boolean =
        when (filter) {
            JournalActionFilter.ALL -> true
            JournalActionFilter.APPLIED ->
                kind == ModificationKind.APPLY || kind == ModificationKind.REAPPLY
            JournalActionFilter.REVERTED -> kind == ModificationKind.REVERT
            JournalActionFilter.UNDONE -> kind == ModificationKind.UNDO
        }

    private fun matchesPeriod(at: String, period: JournalPeriod, today: LocalDate): Boolean {
        if (period == JournalPeriod.ALL) return true
        val date = runCatching { LocalDateTime.parse(at, formatter).toLocalDate() }.getOrNull()
            ?: return false
        return when (period) {
            JournalPeriod.TODAY -> date == today
            JournalPeriod.WEEK -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                date in monday..monday.plusDays(6)
            }

            JournalPeriod.ALL -> true
        }
    }
}
