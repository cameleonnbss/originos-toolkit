package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Tweak

/** The engine result and the one sentence the snackbar shows. */
data class UndoOutcome(
    val result: TweakResult,
    val message: String?,
)

/**
 * Reverts one journalled tweak and names what went back.
 *
 * Kept out of the ViewModel so the whole undo path — read the journal, restore
 * the value, build the localised sentence — can be driven by a JVM test with a
 * fake settings store. The ViewModel only applies the state and reports the
 * failure.
 */
class TweakUndo(
    private val engine: TweakEngine,
    private val catalog: Catalog,
    private val context: Context,
) {

    fun perform(tweakId: String): UndoOutcome {
        // Read the inverse before revert() deletes the journal entry. These are
        // the exact values that go back to the phone, not a guess from the catalog.
        val restored = engine.journal
            .firstOrNull { it.tweakId == tweakId }
            ?.let { RestoreSummary.describe(it.inverse) }
            .orEmpty()

        val result = engine.revert(catalog.tweak(tweakId), tweakId)
        val message = if (result.ok) {
            context.getString(
                R.string.vm_revert_restored,
                result.name,
                restored.ifBlank { context.getString(R.string.vm_revert_default) },
            )
        } else {
            result.errors.firstOrNull()
        }
        return UndoOutcome(result = result, message = message)
    }
}

/** A reversible target that is still in the journal, for the result dialog's button. */
fun Tweak.isUndoable(journal: List<JournalEntry>): Boolean =
    reversible && journal.any { it.tweakId == id }
