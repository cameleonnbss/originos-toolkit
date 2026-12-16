package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.JournalExport
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.model.Action
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class JournalExportTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun entry(
        id: String = "row-1",
        kind: ModificationKind = ModificationKind.APPLY,
        undo: Boolean = true,
    ) = Modification(
        id = id,
        tweakId = "show-touches",
        tweakName = "Afficher les appuis",
        kind = kind,
        at = "2026-12-16T09:30:05",
        oldValue = "0",
        newValue = "1",
        undoActions = if (undo) {
            listOf(Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "0")))
        } else {
            emptyList()
        },
    )

    @Test
    fun theExportIsReadableWithDateActionValuesAndUndoState() {
        val text = JournalExport.format(
            context = context,
            entries = listOf(entry(), entry(id = "row-2", kind = ModificationKind.REVERT, undo = false)),
            exportedAt = "2026-12-16 10:00:00",
        )
        assertTrue(text.contains("OriginOS Toolkit"))
        assertTrue(text.contains("Exported: 2026-12-16 10:00:00"))
        assertTrue(text.contains("2 change(s)"))
        assertTrue(text.contains("2026-12-16 09:30:05"))
        assertTrue(text.contains("Applied"))
        assertTrue(text.contains("Removed"))
        assertTrue(text.contains("Afficher les appuis"))
        assertTrue(text.contains("Before: 0"))
        assertTrue(text.contains("After: 1"))
        assertTrue(text.contains("Undo: available"))
        assertTrue(text.contains("Undo: none"))
        assertTrue(text.contains("2. 2026-12-16 09:30:05"))
    }

    @Test
    fun theExportKeepsTheActiveFiltersAndHandlesAnEmptyList() {
        val filtered = JournalExport.format(
            context = context,
            entries = listOf(entry()),
            exportedAt = "2026-12-16 10:00:00",
            filterSummary = "Afficher · Today · Applied",
        )
        assertTrue(filtered.contains("Filters: Afficher · Today · Applied"))

        val empty = JournalExport.format(
            context = context,
            entries = emptyList(),
            exportedAt = "2026-12-16 10:00:00",
        )
        assertTrue(empty.contains("0 change(s)"))
        assertTrue(empty.contains("No change."))
        assertFalse(empty.contains("Before:"))
    }

    @Test
    fun everyKindHasItsOwnReadableLabel() {
        val kinds = ModificationKind.entries
        kinds.forEach { kind ->
            val text = JournalExport.format(
                context = context,
                entries = listOf(entry(kind = kind)),
                exportedAt = "2026-12-16 10:00:00",
            )
            assertTrue("kind ${kind.id} has a label", text.contains(" — ${kindLabel(kind)} — "))
        }
        assertTrue(kindLabel(ModificationKind.APPLY) != kindLabel(ModificationKind.REVERT))
    }

    @Test
    fun suggestedNameHasTheTimestampAndTextExtension() {
        val name = JournalExport.suggestedName(0L)
        assertTrue(name.startsWith("originos-journal-"))
        assertTrue(name.endsWith(".txt"))
        assertTrue(name.contains("-"))
    }

    @Test
    @Config(qualifiers = "fr")
    fun frenchExportUsesLocalisedWords() {
        val text = JournalExport.format(
            context = context,
            entries = listOf(entry()),
            exportedAt = "2026-12-16 10:00:00",
            filterSummary = "Aujourd’hui",
        )
        assertTrue(text.contains("Journal d’activité"))
        assertTrue(text.contains("Exporté le : 2026-12-16 10:00:00"))
        assertTrue(text.contains("Filtres : Aujourd’hui"))
        assertTrue(text.contains("Avant : 0"))
        assertTrue(text.contains("Après : 1"))
        assertTrue(text.contains("Annulation : possible"))
    }

    private fun kindLabel(kind: ModificationKind): String = when (kind) {
        ModificationKind.APPLY -> context.getString(R.string.journal_kind_apply)
        ModificationKind.REVERT -> context.getString(R.string.journal_kind_revert)
        ModificationKind.REAPPLY -> context.getString(R.string.journal_kind_reapply)
        ModificationKind.UNDO -> context.getString(R.string.journal_kind_undo)
        ModificationKind.RESTORE -> context.getString(R.string.journal_kind_restore)
    }
}
