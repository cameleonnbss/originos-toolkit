package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import dev.cameleonnbss.originostoolkit.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Turns the activity history into a readable text file.
 *
 * One block per change, in the same order as the screen (newest first), with
 * the local date and time, the localised action, the tweak name, the exact
 * values before and after, and whether the row can still be undone. A UTF-8
 * text file opens everywhere without a special tool, which is the point.
 */
object JournalExport {

    /** `originos-journal-20261216-1452.txt`, offered in the save dialog. */
    fun suggestedName(now: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(now))
        return "originos-journal-$stamp.txt"
    }

    fun format(
        context: Context,
        entries: List<Modification>,
        exportedAt: String,
        filterSummary: String? = null,
    ): String {
        val out = StringBuilder()
        out.appendLine(context.getString(R.string.journal_export_header))
        out.appendLine(context.getString(R.string.journal_export_date, exportedAt))
        if (!filterSummary.isNullOrBlank()) {
            out.appendLine(context.getString(R.string.journal_export_filters, filterSummary))
        }
        out.appendLine(context.getString(R.string.journal_result_count, entries.size))
        out.appendLine()
        if (entries.isEmpty()) {
            out.appendLine(context.getString(R.string.journal_export_empty))
            return out.toString()
        }
        entries.forEachIndexed { index, entry ->
            out.appendLine(
                "${index + 1}. ${entry.at.replace('T', ' ')} — ${kindLabel(context, entry.kind)} — ${entry.tweakName}",
            )
            out.appendLine(
                "   " + context.getString(
                    R.string.journal_export_before,
                    entry.oldValue.ifBlank { "—" },
                ),
            )
            out.appendLine(
                "   " + context.getString(
                    R.string.journal_export_after,
                    entry.newValue.ifBlank { "—" },
                ),
            )
            out.appendLine(
                "   " + context.getString(
                    if (entry.undoActions.isEmpty()) {
                        R.string.journal_export_no_undo
                    } else {
                        R.string.journal_export_undo
                    },
                ),
            )
            out.appendLine()
        }
        return out.toString()
    }

    private fun kindLabel(context: Context, kind: ModificationKind): String =
        context.getString(
            when (kind) {
                ModificationKind.APPLY -> R.string.journal_kind_apply
                ModificationKind.REVERT -> R.string.journal_kind_revert
                ModificationKind.REAPPLY -> R.string.journal_kind_reapply
                ModificationKind.UNDO -> R.string.journal_kind_undo
                ModificationKind.RESTORE -> R.string.journal_kind_restore
            },
        )
}
