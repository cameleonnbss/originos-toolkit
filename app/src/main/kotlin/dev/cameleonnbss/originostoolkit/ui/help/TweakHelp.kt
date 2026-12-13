package dev.cameleonnbss.originostoolkit.ui.help

import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Ops

/** How a tweak gets back to its previous state. */
enum class RevertKind {
    /** The catalog names the exact commands to run. */
    EXPLICIT,

    /** The undo journal restores the value read before the write. */
    DERIVED,

    /** A one-shot action with no previous state to restore. */
    NO_UNDO,
}

/**
 * One entry of the per-tweak help reference.
 *
 * The catalog already carries the technical text. This model only decides the
 * two facts the page has to state without guessing: the undo route, and the
 * exact commands when the catalog provides them.
 */
data class TweakHelpSection(
    val tweak: Tweak,
    val kind: RevertKind,
    val revertCommands: List<String>,
)

/**
 * Builds the complete help index from the catalog.
 *
 * Android-free on purpose: the same catalog the app runs is tested in a JVM
 * test, so a new tweak cannot be added without a help entry.
 */
object TweakHelp {

    fun sections(catalog: Catalog): List<TweakHelpSection> =
        catalog.tweaks.map { section(it) }

    fun section(tweak: Tweak): TweakHelpSection {
        // Read the commands even for a declared one-shot: fixed performance mode
        // is one-shot in the journal, but the catalog still names the command
        // that turns it off, and the help page should show it.
        val commands = tweak.revert.flatMap { action ->
            // A malformed revert action must not hide the whole help page.
            runCatching { Ops.shellCalls(action).map { it.render() } }.getOrDefault(emptyList())
        }
        val kind = when {
            !tweak.reversible -> RevertKind.NO_UNDO
            commands.isNotEmpty() -> RevertKind.EXPLICIT
            else -> RevertKind.DERIVED
        }
        return TweakHelpSection(tweak, kind, commands)
    }

    /** Position of [tweakId] in [sections], or -1 when it is not in the catalog. */
    fun indexOf(sections: List<TweakHelpSection>, tweakId: String): Int =
        sections.indexOfFirst { it.tweak.id == tweakId }
}
