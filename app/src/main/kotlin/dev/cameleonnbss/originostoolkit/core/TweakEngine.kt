package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.Ops
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider

class EngineException(message: String) : Exception(message)

data class StepOutcome(
    val label: String,
    val command: String,
    val output: String,
    val ok: Boolean,
)

/** The value one action replaced, kept for the modification log. */
data class ValueChange(
    val target: String,
    val oldValue: String,
    val newValue: String,
)

data class TweakResult(
    val tweakId: String,
    val name: String,
    val steps: List<StepOutcome> = emptyList(),
    val skipped: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val reverted: Boolean = false,
    val dryRun: Boolean = false,
    /** The write succeeded, but the effect starts on the next boot. */
    val rebootRequired: Boolean = false,
    /** Old and new values, one entry per target, for the modification log. */
    val changes: List<ValueChange> = emptyList(),
) {
    val ok: Boolean get() = errors.isEmpty()

    val appliedCount: Int get() = steps.count { it.ok }
}

/**
 * Applies and reverts tweaks, journalling every change.
 *
 * Behaviour is intentionally identical to the Python engine in
 * `cli/originos_toolkit/engine.py`, and both are covered by tests that assert
 * the same invariants. The order is always:
 *
 *   1. read the previous state of everything we are about to touch;
 *   2. persist the inverse;
 *   3. only then write.
 */
class TweakEngine(
    private val providers: RunnerProvider,
    private val journalStore: JournalStore,
    private val history: ModificationStore? = null,
    private val snapshots: SnapshotStore? = null,
) {

    /** When true, nothing is executed and no journal is written. */
    var dryRun: Boolean = false

    /** Keeps the safety net from recording itself while a restore runs. */
    private var restoring = false

    private val entries: MutableList<JournalEntry> = journalStore.load().toMutableList()

    val journal: List<JournalEntry> get() = entries.toList()

    fun isApplied(tweakId: String): Boolean = entries.any { it.tweakId == tweakId }

    // -- access ------------------------------------------------------------

    /**
     * Why the runner we have cannot safely run [actions], or `null` when it can.
     *
     * Checked *before* anything is executed and for the whole tweak at once: a
     * tweak that writes to both `system` and `global` would otherwise half
     * apply, with the journal holding an inverse it can never run.
     */
    fun refusalFor(actions: List<Action>): String? {
        val required = Access.of(actions)
        val runner = providers.active

        if (!runner.level.covers(required)) {
            return when (required) {
                AccessLevel.SHELL ->
                    "needs the shell user: start Shizuku (or run the generated script over adb)."
                AccessLevel.SETTINGS ->
                    "needs \"modify system settings\" on this app: Settings → Apps → " +
                        "OriginOS Toolkit → Special access."
                AccessLevel.NONE -> null
            }
        }

        if (required != AccessLevel.NONE && !runner.canWrite) {
            return "needs write access: grant \"modify system settings\" to this app " +
                "(Settings → Apps → Special access), or start Shizuku."
        }

        return null
    }

    fun refusalFor(tweak: Tweak): String? = refusalFor(tweak.actions + tweak.revert)

    /** True when the active runner can run the whole tweak. */
    fun canRun(tweak: Tweak): Boolean = refusalFor(tweak) == null

    // -- probes ------------------------------------------------------------

    fun probe(tweak: Tweak): Map<String, String?> {
        val states = linkedMapOf<String, String?>()
        tweak.actions.forEach { action ->
            val call = Ops.probeFor(action) ?: return@forEach
            if (dryRun) {
                // A preview must not touch the device; delta ops are resolved
                // against a sane default so the preview stays readable.
                states[action.target] = if (action.op == "wm_density_delta") DEFAULT_DENSITY else null
                return@forEach
            }
            val result = providers.active.exec(call)
            if (!result.ok && result.stdout.isBlank()) {
                throw EngineException("could not read ${action.target}: ${result.output}")
            }
            states[action.target] = Ops.interpretProbe(action, result.stdout)
        }
        return states
    }

    fun inverseFor(tweak: Tweak, states: Map<String, String?>): List<Action> =
        if (tweak.revert.isNotEmpty()) {
            tweak.revert
        } else {
            tweak.actions.mapNotNull { Ops.inverseAction(it, states[it.target]) }
        }

    /**
     * The commands that would run, without running them.
     *
     * `probe` is switched to dry-run internally so a preview never reads from
     * the device either, while relative ops still resolve to something usable.
     */
    fun plan(tweak: Tweak): List<ShellCall> {
        val wasDryRun = dryRun
        dryRun = true
        val states = try {
            probe(tweak)
        } finally {
            dryRun = wasDryRun
        }
        return tweak.actions.flatMap { Ops.shellCalls(it, states[it.target]) }
    }

    // -- apply / revert ----------------------------------------------------

    fun apply(tweak: Tweak, force: Boolean = false): TweakResult {
        val steps = mutableListOf<StepOutcome>()
        val skipped = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val wasApplied = isApplied(tweak.id)
        val previousIndex = entries.indexOfFirst { it.tweakId == tweak.id }
        val previousEntry = entries.getOrNull(previousIndex)

        if (wasApplied && !force && !dryRun) {
            // Re-applying would snapshot the already-modified state and quietly
            // break the revert. Refuse, and keep the original inverse.
            skipped += "${tweak.id} is already applied"
            return TweakResult(tweak.id, tweak.name, skipped = skipped, dryRun = dryRun)
        }

        // A dry run always previews, so a user without Shizuku can still see
        // exactly what the commands would be, and what they would need.
        if (!dryRun) {
            refusalFor(tweak)?.let { refusal ->
                return TweakResult(
                    tweakId = tweak.id,
                    name = tweak.name,
                    errors = listOf("${tweak.id} $refusal"),
                    dryRun = false,
                )
            }
        }

        val states = probe(tweak)
        val inverses = inverseFor(tweak, states)

        if (!dryRun && !restoring) {
            // The safety point is taken before the journal changes, so it still
            // describes the phone as it was before this tap.
            snapshots?.record("Avant « ${tweak.name} »", entries.toList())
        }

        if (!dryRun) {
            if (inverses.isNotEmpty() || tweak.revert.isNotEmpty()) {
                record(tweak.id, tweak.name, inverses)
            } else if (tweak.reversible) {
                errors += "refusing to apply ${tweak.id}: no inverse could be derived"
                return TweakResult(tweak.id, tweak.name, errors = errors, dryRun = dryRun)
            }
        }

        tweak.actions.forEach { action ->
            val calls = Ops.shellCalls(action, states[action.target])
            if (calls.isEmpty()) {
                skipped += "${action.op} (${action.target}) could not be resolved"
                return@forEach
            }
            calls.forEach { call ->
                val command = call.render()
                if (dryRun) {
                    steps += StepOutcome(action.target, command, "(dry run)", ok = true)
                    return@forEach
                }
                val result = providers.active.exec(call)
                steps += StepOutcome(action.target, command, result.output, result.ok)
                if (!result.ok) errors += "$command -> ${result.output}"
            }
        }

        // The inverse is persisted before writing so a partial change can be
        // reverted. If *nothing* reached the device, however, keeping that row
        // would make the UI claim the tweak is applied and offer a revert for
        // a change that never happened. Restore the journal as it was.
        if (!dryRun && errors.isNotEmpty() && steps.none { it.ok }) {
            entries.removeAll { it.tweakId == tweak.id }
            if (previousEntry != null) {
                entries.add(previousIndex.coerceIn(0, entries.size), previousEntry)
            }
            journalStore.save(entries)
        }

        val changes = changesFor(tweak.actions, states)
        if (!dryRun && errors.isEmpty()) {
            log(
                kind = if (wasApplied) ModificationKind.REAPPLY else ModificationKind.APPLY,
                tweakId = tweak.id,
                tweakName = tweak.name,
                oldValue = summarize(changes, old = true),
                newValue = summarize(changes, old = false),
                undoActions = inverses,
                redoActions = tweak.actions,
            )
        }

        return TweakResult(
            tweak.id,
            tweak.name,
            steps,
            skipped,
            errors,
            dryRun = dryRun,
            rebootRequired = tweak.requiresReboot && errors.isEmpty(),
            changes = changes,
        )
    }

    fun revert(tweak: Tweak?, tweakId: String): TweakResult {
        val entry = entries.firstOrNull { it.tweakId == tweakId }
        val inverses = entry?.inverse ?: tweak?.revert?.takeIf { it.isNotEmpty() }
        ?: throw EngineException(
            "nothing to revert for $tweakId: it is not in the journal and the catalog " +
                "defines no explicit revert"
        )

        val steps = mutableListOf<StepOutcome>()
        val errors = mutableListOf<String>()
        val currentValue = history?.load()?.lastOrNull { it.tweakId == tweakId }?.newValue.orEmpty()
        val restoredValue = inverses.joinToString("\n") { action ->
            "${action.target}=${valueOf(action)}"
        }

        if (!dryRun) {
            refusalFor(inverses)?.let { refusal ->
                return TweakResult(
                    tweakId = tweakId,
                    name = entry?.name ?: tweak?.name ?: tweakId,
                    errors = listOf("cannot revert $tweakId: it $refusal"),
                    reverted = true,
                    dryRun = false,
                )
            }
        }

        inverses.forEach { action ->
            Ops.shellCalls(action).forEach { call ->
                val command = call.render()
                if (dryRun) {
                    steps += StepOutcome(action.target, command, "(dry run)", ok = true)
                    return@forEach
                }
                val result = providers.active.exec(call)
                steps += StepOutcome(action.target, command, result.output, result.ok)
                if (!result.ok) errors += "$command -> ${result.output}"
            }
        }

        val outcome = TweakResult(
            tweakId = tweakId,
            name = entry?.name ?: tweak?.name ?: tweakId,
            steps = steps,
            errors = errors,
            reverted = true,
            dryRun = dryRun,
            changes = listOf(
                ValueChange(tweakId, currentValue, restoredValue),
            ),
        )
        if (!dryRun && entry != null && outcome.ok) forget(tweakId)
        if (!dryRun && outcome.ok) {
            log(
                kind = ModificationKind.REVERT,
                tweakId = tweakId,
                tweakName = outcome.name,
                oldValue = currentValue,
                newValue = restoredValue,
                undoActions = tweak?.actions.orEmpty(),
                redoActions = inverses,
            )
        }
        return outcome
    }

    /**
     * Undoes one history row, including rows that are not the latest change.
     *
     * The row carries its own inverse, so an old change can be restored without
     * guessing from the current journal. When the catalog knows the tweak, the
     * active journal is synchronised with what the device now says; otherwise
     * only the history grows, which is still honest.
     */
    fun undoModification(entry: Modification, tweak: Tweak?): TweakResult {
        if (entry.undoActions.isEmpty()) {
            return TweakResult(
                tweakId = entry.tweakId,
                name = entry.tweakName,
                errors = listOf(
                    "cannot undo ${entry.tweakId}: this change has no recorded inverse",
                ),
                reverted = true,
            )
        }

        if (!dryRun) {
            refusalFor(entry.undoActions)?.let { refusal ->
                return TweakResult(
                    tweakId = entry.tweakId,
                    name = entry.tweakName,
                    errors = listOf("cannot undo ${entry.tweakId}: it $refusal"),
                    reverted = true,
                )
            }
        }

        val steps = mutableListOf<StepOutcome>()
        val errors = mutableListOf<String>()
        entry.undoActions.forEach { action ->
            Ops.shellCalls(action).forEach { call ->
                val command = call.render()
                if (dryRun) {
                    steps += StepOutcome(action.target, command, "(dry run)", ok = true)
                    return@forEach
                }
                val result = providers.active.exec(call)
                steps += StepOutcome(action.target, command, result.output, result.ok)
                if (!result.ok) errors += "$command -> ${result.output}"
            }
        }

        val outcome = TweakResult(
            tweakId = entry.tweakId,
            name = entry.tweakName,
            steps = steps,
            errors = errors,
            reverted = true,
            dryRun = dryRun,
            changes = listOf(ValueChange(entry.tweakName, entry.newValue, entry.oldValue)),
        )

        if (!dryRun && outcome.ok) {
            if (tweak != null) {
                runCatching { status(tweak) }.getOrNull()?.let { applied ->
                    if (applied) {
                        val states = runCatching { probe(tweak) }.getOrDefault(emptyMap())
                        record(tweak.id, tweak.name, inverseFor(tweak, states))
                    } else {
                        forget(tweak.id)
                    }
                }
            }
            log(
                kind = ModificationKind.UNDO,
                tweakId = entry.tweakId,
                tweakName = entry.tweakName,
                oldValue = entry.newValue,
                newValue = entry.oldValue,
                undoActions = entry.redoActions,
                redoActions = entry.undoActions,
            )
        }
        return outcome
    }

    /**
     * Puts the complete state of one safety point back.
     *
     * "Complete" means the set of applied tweaks, not one row: current entries
     * are reverted, then every tweak in the snapshot is applied again from the
     * catalog. A safety point is recorded before the restore, so the restore
     * itself can be undone.
     */
    fun restoreSnapshot(
        snapshot: ConfigSnapshot,
        catalog: dev.cameleonnbss.originostoolkit.core.model.Catalog,
    ): TweakResult {
        val before = entries.toList()
        if (!dryRun) snapshots?.record("Avant Tout restaurer", before)
        val undo = before.flatMap { it.inverse }
        val errors = mutableListOf<String>()
        restoring = true
        try {
            revertAll().forEach { result ->
                errors += result.errors
            }
            snapshot.entries.forEach { entry ->
                val tweak = catalog.tweak(entry.tweakId)
                if (tweak == null) {
                    errors += "${entry.tweakId} n'est plus dans le catalogue"
                } else {
                    errors += apply(tweak).errors
                }
            }
        } finally {
            restoring = false
        }
        val store = history
        if (!dryRun && store != null) {
            store.append(
                Modification(
                    id = store.newId(),
                    tweakId = RESTORE_ID,
                    tweakName = "Tout restaurer",
                    kind = ModificationKind.RESTORE,
                    at = store.now(),
                    oldValue = "${before.size} tweak(s) appliqués",
                    newValue = "${snapshot.entries.size} tweak(s) restaurés",
                    undoActions = undo,
                    redoActions = emptyList(),
                ),
            )
        }
        return TweakResult(
            tweakId = RESTORE_ID,
            name = "Tout restaurer",
            errors = errors,
            dryRun = dryRun,
        )
    }

    /** Newest first, as the dedicated screen shows it. */
    fun modifications(): List<Modification> = history?.load().orEmpty().asReversed()

    /**
     * Reverts the whole journal, newest first.
     *
     * A failure is reported as a result rather than silently dropped: the old
     * version used `mapNotNull { runCatching { … }.getOrNull() }`, so a revert
     * that threw simply vanished and the caller counted a shorter, "successful"
     * list. Snapshotted to ids first, because [revert] mutates [entries].
     */
    fun revertAll(): List<TweakResult> =
        entries.asReversed().map { it.tweakId }.map { tweakId ->
            runCatching { revert(null, tweakId) }.getOrElse { error ->
                TweakResult(
                    tweakId = tweakId,
                    name = entries.firstOrNull { it.tweakId == tweakId }?.name ?: tweakId,
                    errors = listOf(
                        "could not revert $tweakId: ${error.message ?: error::class.java.simpleName}",
                    ),
                    reverted = true,
                    dryRun = dryRun,
                )
            }
        }

    /**
     * Last-resort reset: restore factory display metrics, then revert the
     * journal. Reachable from Settings even when the UI looks wrong, because a
     * bad density is the one way a no-root tweak can make a phone awkward.
     */
    fun panicReset(): List<TweakResult> {
        val steps = mutableListOf<StepOutcome>()
        val errors = mutableListOf<String>()
        listOf(
            ShellCall.Argv(listOf("wm", "density", "reset")),
            ShellCall.Argv(listOf("wm", "size", "reset")),
        ).forEach { call ->
            if (dryRun) {
                steps += StepOutcome("display metrics", call.render(), "(dry run)", ok = true)
                return@forEach
            }
            val result = providers.active.exec(call)
            steps += StepOutcome("display metrics", call.render(), result.output, result.ok)
            if (!result.ok) errors += "${call.render()} -> ${result.output}"
        }
        val reset = TweakResult("panic-reset", "Panic reset", steps, errors = errors, dryRun = dryRun)
        return listOf(reset) + revertAll()
    }

    // -- status ------------------------------------------------------------

    /** True/false when the state is readable, `null` when it is not. */
    fun status(tweak: Tweak): Boolean? {
        var verdict: Boolean? = null
        tweak.actions.forEach { action ->
            val call = Ops.probeFor(action) ?: return@forEach
            val expected = Ops.expectedState(action) ?: return@forEach
            val result = providers.active.exec(call)
            val state = Ops.interpretProbe(action, result.stdout)
            verdict = (verdict ?: true) && state == expected
        }
        return verdict
    }

    // -- journal mutations -------------------------------------------------

    private fun record(tweakId: String, name: String, inverse: List<Action>) {
        entries.removeAll { it.tweakId == tweakId }
        entries += JournalEntry(tweakId, name, journalStore.now(), inverse)
        journalStore.save(entries)
    }

    private fun forget(tweakId: String) {
        entries.removeAll { it.tweakId == tweakId }
        journalStore.save(entries)
    }

    // -- modification history ---------------------------------------------

    private fun log(
        kind: ModificationKind,
        tweakId: String,
        tweakName: String,
        oldValue: String,
        newValue: String,
        undoActions: List<Action>,
        redoActions: List<Action>,
    ) {
        val store = history ?: return
        if (dryRun) return
        store.append(
            Modification(
                id = store.newId(),
                tweakId = tweakId,
                tweakName = tweakName,
                kind = kind,
                at = store.now(),
                oldValue = oldValue,
                newValue = newValue,
                undoActions = undoActions,
                redoActions = redoActions,
            ),
        )
    }

    private fun changesFor(
        actions: List<Action>,
        states: Map<String, String?>,
    ): List<ValueChange> = actions.map { action ->
        ValueChange(
            target = action.target,
            oldValue = states[action.target].orEmpty(),
            newValue = valueOf(action),
        )
    }

    private fun summarize(changes: List<ValueChange>, old: Boolean): String =
        if (changes.size == 1) {
            (if (old) changes.first().oldValue else changes.first().newValue).ifEmpty { "—" }
        } else {
            changes.joinToString("\n") { change ->
                val value = if (old) change.oldValue else change.newValue
                "${change.target}=${value.ifEmpty { "—" }}"
            }
        }

    /** The state the action leaves behind, in the same vocabulary as probes. */
    private fun valueOf(action: Action): String = when (action.op) {
        "settings_put", "device_config_put", "wm_density_set" -> action.settingValue
            ?: action.string("value").orEmpty()
        "settings_delete", "device_config_delete", "wm_density_reset" -> ""
        "pm_enable", "overlay_enable" -> "enabled"
        "pm_disable", "overlay_disable" -> "disabled"
        "svc" -> if (action.bool("enable") == true) "enabled" else "disabled"
        "cmd" -> action.stringList("args").joinToString(" ")
        "shell" -> action.string("command").orEmpty()
        else -> ""
    }

    companion object {
        /** Used only to make previews of relative ops readable. */
        const val DEFAULT_DENSITY = "460"
        const val RESTORE_ID = "__restore__"
    }
}
