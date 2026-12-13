package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Tweak

/** Why an imported selection did not produce a write. */
enum class SelectionNote {
    ALREADY_APPLIED,
    NOT_IN_CATALOG,
    NEEDS_ACCESS,
    SKIPPED,
    FAILED,
}

/** One line of the report shown after an import. */
data class SelectionItem(
    val id: String,
    val name: String,
    val note: SelectionNote? = null,
    /** The real engine message when [note] is FAILED. */
    val detail: String? = null,
)

/**
 * What an imported selection actually did, split into the three answers a
 * person needs: it ran, it needed no work, or it was refused.
 *
 * The split is not cosmetic. A profile that silently turns a refusal into
 * "applied" is the bug this report exists to prevent.
 */
data class SelectionReport(
    val applied: List<SelectionItem> = emptyList(),
    val ignored: List<SelectionItem> = emptyList(),
    val refused: List<SelectionItem> = emptyList(),
) {
    val total: Int get() = applied.size + ignored.size + refused.size
    val empty: Boolean get() = total == 0
}

/**
 * Exports the applied tweaks and applies them again on a different device state.
 *
 * Android-free on purpose, so the whole round trip is tested on the JVM with a
 * real preferences/journal implementation and a fake shell.
 */
object SelectionTransfer {

    /** The journal is the selection: exactly what this phone has applied. */
    fun export(journal: List<JournalEntry>): ProfileFile =
        ProfileFileCodec.selection(journal.map { it.tweakId }.distinct())

    /**
     * Applies [profile] and reports every id.
     *
     * [isApplied] is checked before [run]: re-applying a journaled tweak would
     * snapshot the already-modified value and break its original undo. Those
     * ids are ignored, not forced.
     */
    fun apply(
        profile: ProfileFile,
        catalog: Catalog,
        canRun: (Tweak) -> Boolean,
        isApplied: (String) -> Boolean,
        run: (Tweak) -> TweakResult,
    ): SelectionReport {
        val applied = mutableListOf<SelectionItem>()
        val ignored = mutableListOf<SelectionItem>()
        val refused = mutableListOf<SelectionItem>()

        profile.tweakIds.forEach { id ->
            val tweak = catalog.tweak(id)
            when {
                tweak == null -> ignored += SelectionItem(
                    id = id,
                    name = id,
                    note = SelectionNote.NOT_IN_CATALOG,
                )

                isApplied(id) -> ignored += SelectionItem(
                    id = id,
                    name = tweak.name,
                    note = SelectionNote.ALREADY_APPLIED,
                )

                !canRun(tweak) -> refused += SelectionItem(
                    id = id,
                    name = tweak.name,
                    note = SelectionNote.NEEDS_ACCESS,
                )

                else -> {
                    val result = runCatching { run(tweak) }.getOrElse { error ->
                        TweakResult(
                            tweakId = tweak.id,
                            name = tweak.name,
                            errors = listOf(error.message ?: error::class.java.simpleName),
                        )
                    }
                    when {
                        result.errors.isNotEmpty() -> refused += SelectionItem(
                            id = id,
                            name = tweak.name,
                            note = SelectionNote.FAILED,
                            detail = result.errors.first(),
                        )

                        result.skipped.isNotEmpty() -> ignored += SelectionItem(
                            id = id,
                            name = tweak.name,
                            note = SelectionNote.SKIPPED,
                            detail = result.skipped.first(),
                        )

                        else -> applied += SelectionItem(id = id, name = tweak.name)
                    }
                }
            }
        }
        return SelectionReport(applied = applied, ignored = ignored, refused = refused)
    }
}
