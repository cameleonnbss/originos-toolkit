package dev.cameleonnbss.originostoolkit.ui

import android.content.Intent
import android.os.Build
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.cameleonnbss.originostoolkit.BuildConfig
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AnimationScale
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.BackupCodec
import dev.cameleonnbss.originostoolkit.core.ConsoleLog
import dev.cameleonnbss.originostoolkit.core.ConfigImportPreview
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.DeviceInfo
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.DiagnosticInput
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.Diagnostics
import dev.cameleonnbss.originostoolkit.core.FpsSampler
import dev.cameleonnbss.originostoolkit.core.FirstSteps
import dev.cameleonnbss.originostoolkit.core.FirstStepsProgress
import dev.cameleonnbss.originostoolkit.core.DeviceProfile
import dev.cameleonnbss.originostoolkit.core.EngineException
import dev.cameleonnbss.originostoolkit.core.FrameLock
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ProfileFileCodec
import dev.cameleonnbss.originostoolkit.core.RestoreReport
import dev.cameleonnbss.originostoolkit.core.RootCheck
import dev.cameleonnbss.originostoolkit.core.SelectionReport
import dev.cameleonnbss.originostoolkit.core.SelectionTransfer
import dev.cameleonnbss.originostoolkit.core.SpecialAccess
import dev.cameleonnbss.originostoolkit.core.Suggestion
import dev.cameleonnbss.originostoolkit.core.Suggestions
import dev.cameleonnbss.originostoolkit.core.TweakFilter
import dev.cameleonnbss.originostoolkit.core.TweakResult
import dev.cameleonnbss.originostoolkit.core.TweakSearch
import dev.cameleonnbss.originostoolkit.core.TweakSupport
import dev.cameleonnbss.originostoolkit.core.TweakCompatibility
import dev.cameleonnbss.originostoolkit.core.UpdateBanner
import dev.cameleonnbss.originostoolkit.core.UpdateChecker
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuBridge
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.service.FavoriteTileService
import dev.cameleonnbss.originostoolkit.service.FpsOverlayService
import dev.cameleonnbss.originostoolkit.service.PerAppRefreshService
import dev.cameleonnbss.originostoolkit.service.RestoreNotification
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The command preview shown before anything runs. */
data class PreviewState(val title: String, val commands: List<String>)

/** The row the bottom bar's Annuler button acts on. */
data class QuickUndo(val entry: Modification)

data class ToolkitUiState(
    val catalog: Catalog,
    val catalogError: String? = null,
    val snapshot: DeviceSnapshot? = null,
    val shizuku: ShizukuState = ShizukuState(),
    /** Detected once per read; the app never uses root, it only reports it. */
    val rootAvailable: Boolean = false,
    val journal: List<JournalEntry> = emptyList(),
    /** Apply / revert / reapply events, newest first. */
    val history: List<Modification> = emptyList(),
    /** The last ten complete configurations, newest first. */
    val snapshots: List<ConfigSnapshot> = emptyList(),
    /** The recognised / unknown / ignored counts of an imported config. */
    val importReport: ConfigImportPreview? = null,
    val busy: Boolean = false,
    val message: String? = null,
    /** Present while the snackbar must show an Annuler action for [message]. */
    val quickUndo: QuickUndo? = null,
    /** Newest first, at most five; shown when the search field is empty. */
    val recentSearches: List<String> = emptyList(),
    val lastResult: TweakResult? = null,
    val preview: PreviewState? = null,
    val installed: Set<String> = emptySet(),
    val disabled: Set<String> = emptySet(),
    /** Package name → the name the user actually sees in the launcher. */
    val packageLabels: Map<String, String> = emptyMap(),
    /** True when the last package read went through Shizuku rather than this app. */
    val packagesViaShell: Boolean = false,
    val packagesLoaded: Boolean = false,
    val experimentalEnabled: Boolean = false,
    val verifiedOnly: Boolean = false,
    /** Starred tweak ids, highest in the list and kept across restarts. */
    val favorites: Set<String> = emptySet(),
    val currentRefreshRate: Float? = null,
    val supportedRates: List<Float> = emptyList(),
    val defaultRefreshRate: Int = 0,
    val perAppRates: Map<String, Int> = emptyMap(),
    val overlayEnabled: Boolean = false,
    val watcherEnabled: Boolean = false,
    val commandOutput: String? = null,
    val apps: List<AppEntry> = emptyList(),
    val accessLevel: AccessLevel = AccessLevel.NONE,
    val writeSettingsGranted: Boolean = false,
    val runnerLabel: String = "",
    /** Why the last attempt to start Shizuku's shell helper failed, if it did. */
    val helperError: String? = null,
    /** The window / transition / animator scale in use right now, when readable. */
    val animationScale: Float? = null,
    /** Command console transcript, oldest first, restored from preferences. */
    val console: List<ConsoleRun> = emptyList(),
    /** The applied/ignored/refused report shown after a selection import. */
    val selectionReport: SelectionReport? = null,
    /** The frame rate the user pinned, or 0 when nothing is pinned. */
    val frameLockHz: Int = 0,
    /** True when the engineering surfaces (console, developer rows) are shown. */
    val advancedMode: Boolean = false,
    /**
     * What the last launch detected about this device.
     *
     * Recomputed from the snapshot on every read, so it follows a change of
     * access or a change of refresh rate without any extra work here.
     */
    val suggestions: List<Suggestion> = emptyList(),
    /** A newer GitHub release, once the silent check has found one. */
    val updateBanner: UpdateBanner? = null,
    /** True once a restore changed the look, the language or the launcher icon. */
    val restoreRestartPending: Boolean = false,
) {
    /**
     * True when *something* can be written: either Shizuku is up, or the user
     * granted this app the right to write the system settings namespace.
     */
    val canWrite: Boolean get() = shizuku.ready || writeSettingsGranted

    /** True when this app is running with no Shizuku at all. */
    val noShizukuMode: Boolean get() = !shizuku.ready

    /**
     * Whether [tweak] can actually run right now.
     *
     * Deliberately not a global "is Shizuku running" question: a tweak that only
     * touches the `system` namespace runs fine without Shizuku once the settings
     * grant is in place, and the UI should say so instead of refusing it.
     */
    fun canRun(tweak: Tweak): Boolean = when (Access.of(tweak)) {
        AccessLevel.NONE -> true
        AccessLevel.SETTINGS -> writeSettingsGranted || shizuku.ready
        AccessLevel.SHELL -> shizuku.ready
    }

    /** The phone facts the compatibility rule reads. */
    fun deviceProfile(): DeviceProfile = DeviceProfile.from(
        snapshot = snapshot,
        shellReady = shizuku.ready,
        settingsGranted = writeSettingsGranted,
    )

    /** Works, check it, or not supported, with the reason for that verdict. */
    fun supportFor(tweak: Tweak): TweakSupport =
        TweakCompatibility.evaluate(tweak, deviceProfile())

    /** The three real states shown by the first-steps page. */
    fun firstStepsProgress(): FirstStepsProgress = FirstSteps.progress(
        helperReady = shizuku.ready,
        writeSettingsGranted = writeSettingsGranted,
        shellReady = shizuku.ready,
        firstTweakApplied = journal.isNotEmpty() || history.any {
            it.kind == dev.cameleonnbss.originostoolkit.core.ModificationKind.APPLY ||
                it.kind == dev.cameleonnbss.originostoolkit.core.ModificationKind.REAPPLY
        },
    )

    /**
     * One sentence explaining what is missing, or `null` when nothing is.
     *
     * A resource id, not a string: these two sentences were the last hard-coded
     * English in the interface, so a French or Chinese build showed them as-is.
     */
    @StringRes
    fun accessHintRes(tweak: Tweak): Int? = when {
        canRun(tweak) -> null
        Access.of(tweak) == AccessLevel.SHELL -> R.string.tweaks_hint_shell
        else -> R.string.tweaks_hint_settings
    }

    fun isApplied(tweakId: String): Boolean = journal.any { it.tweakId == tweakId }

    /** Tweaks that pass the catalog visibility rules. Favorites come first. */
    fun visibleTweaks(category: String?): List<Tweak> = catalog.tweaks
        .filter { tweak ->
            (category == null || tweak.category == category) &&
                (!verifiedOnly || tweak.verified) &&
                (experimentalEnabled || tweak.category != EXPERIMENTAL_CATEGORY)
        }
        // sortedBy is stable: inside the two groups the catalog order stays.
        .sortedBy { if (it.id in favorites) 0 else 1 }

    /** The list after search and the selected one-tap filter. */
    fun filteredTweaks(
        category: String?,
        query: String,
        filter: TweakFilter?,
    ): List<Tweak> = TweakSearch.filter(
        visibleTweaks(category).filter { tweak ->
            when (filter) {
                TweakFilter.NO_SHIZUKU -> Access.runsWithoutShizuku(tweak)
                TweakFilter.FAVORITES -> tweak.id in favorites
                TweakFilter.APPLIED -> isApplied(tweak.id)
                null -> true
            }
        },
        query,
    )

    companion object {
        const val EXPERIMENTAL_CATEGORY = "experimental"
    }
}

class ToolkitViewModel(private val container: AppContainer) : ViewModel() {

    /** Held for the duration of one unit of background work. */
    private val work = java.util.concurrent.Semaphore(1, true)

    /** One silent update check per ViewModel, never one per screen. */
    private var updateCheckStarted = false

    private val _state = MutableStateFlow(
        ToolkitUiState(
            catalog = container.catalog,
            catalogError = container.catalogError,
            experimentalEnabled = container.prefs.experimentalEnabled,
            verifiedOnly = container.prefs.verifiedOnly,
            favorites = container.prefs.favoriteTweaks,
            snapshots = container.snapshots.load(),
            advancedMode = container.prefs.advancedMode,
            defaultRefreshRate = container.prefs.defaultRefreshRate,
            perAppRates = container.prefs.perAppRates(),
            overlayEnabled = container.prefs.overlayEnabled,
            watcherEnabled = container.prefs.refreshWatcherEnabled,
            animationScale = AnimationScale.read(container.appContext),
            frameLockHz = container.prefs.frameLockHz,
            rootAvailable = RootCheck.isRooted(),
            console = container.prefs.consoleHistory,
            recentSearches = container.prefs.recentSearches(),
        ),
    )
    val state: StateFlow<ToolkitUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            ShizukuBridge.state.collect { shizuku ->
                _state.update { it.copy(shizuku = shizuku) }
                // Binding is idempotent, and doing it here means the helper is
                // already up by the time the user taps Apply.
                if (shizuku.ready) container.shellProvider.connect()
            }
        }
        refresh()
    }

    // -- reading -----------------------------------------------------------

    fun refresh() = background { readIntoState() }

    /**
     * Re-reads everything the UI derives from the device.
     *
     * Split out of [refresh] so an action that is already holding the single
     * work permit can re-read too. Calling `refresh()` from inside `exclusive`
     * used to be a silent no-op — the permit was taken, so the follow-up read
     * was dropped — which is why a panic reset left the old density on screen.
     */
    private suspend fun readIntoState() {
        if (ShizukuBridge.state.value.ready) container.shellProvider.connect()
        val snapshot = container.snapshot()
        _state.update {
            it.copy(
                snapshot = snapshot,
                accessLevel = container.accessLevel,
                writeSettingsGranted = container.writeSettingsGranted(),
                runnerLabel = container.shell.label,
                helperError = container.shellProvider.helperError,
                journal = container.engine.journal,
                history = container.engine.modifications(),
                snapshots = container.snapshots.load(),
                currentRefreshRate = container.currentRefreshRate(),
                supportedRates = container.supportedRefreshRates(),
                experimentalEnabled = container.prefs.experimentalEnabled,
                verifiedOnly = container.prefs.verifiedOnly,
                favorites = container.prefs.favoriteTweaks,
                advancedMode = container.prefs.advancedMode,
                defaultRefreshRate = container.prefs.defaultRefreshRate,
                perAppRates = container.prefs.perAppRates(),
                overlayEnabled = container.prefs.overlayEnabled,
                watcherEnabled = container.prefs.refreshWatcherEnabled,
                animationScale = AnimationScale.read(container.appContext),
                frameLockHz = container.prefs.frameLockHz,
                rootAvailable = RootCheck.isRooted(),
                recentSearches = container.prefs.recentSearches(),
            )
        }
        // The suggestion pass runs after the read above, against the state it
        // just produced: it is a function of the snapshot, the access level and
        // the journal, so doing it here means it can never be stale.
        _state.update { current ->
            val runnable = current.catalog.tweaks.filter { tweak ->
                current.canRun(tweak) &&
                    (current.experimentalEnabled || tweak.category != ToolkitUiState.EXPERIMENTAL_CATEGORY)
            }
            current.copy(
                suggestions = Suggestions.detect(
                    snapshot = current.snapshot,
                    peakHz = current.supportedRates.maxOrNull(),
                    currentHz = current.currentRefreshRate,
                    canWrite = current.canWrite,
                    shellReady = current.shizuku.ready,
                    applied = current.journal.map { it.tweakId }.toSet(),
                    runnable = runnable,
                    dismissed = container.prefs.dismissedSuggestions,
                    frameLockHz = current.frameLockHz,
                ),
            )
        }
    }

    /**
     * Puts one dashboard suggestion away, forever.
     *
     * Persisted by suggestion id rather than by tweak id, so a dismissal is not
     * carried over to an unrelated recommendation.
     */
    fun dismissSuggestion(id: String) {
        container.prefs.dismissedSuggestions = container.prefs.dismissedSuggestions + id
        _state.update { current ->
            current.copy(suggestions = current.suggestions.filterNot { it.id == id })
        }
    }

    /** Stars or unstars one tweak; the write is synchronous so a quick restart keeps it. */
    fun toggleFavorite(tweakId: String) {
        val next = _state.value.favorites.toMutableSet().apply {
            if (!add(tweakId)) remove(tweakId)
        }.toSet()
        container.prefs.favoriteTweaks = next
        _state.update { it.copy(favorites = next) }
        // The favorites widget and the quick-settings tile read this set: redraw
        // them now instead of waiting for an unrelated apply or a resume.
        WidgetUpdater.refreshAll(container.appContext)
        FavoriteTileService.requestRefresh(container.appContext)
    }

    fun refreshShizuku() = ShizukuBridge.refresh()

    /** Opens Shizuku's own permission dialog (or no-ops if it is not running). */
    fun requestShizukuPermission() = ShizukuBridge.requestPermission(REQUEST_CODE)

    /**
     * Opens the *modify system settings* screen for this app.
     *
     * This is the whole setup for the no-Shizuku path: one toggle, and every
     * tweak in the `system` namespace becomes usable.
     */
    fun requestWriteSettings() {
        val intent = container.writeSettingsIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { container.appContext.startActivity(intent) }.onFailure {
            _state.update {
                it.copy(message = container.appContext.getString(dev.cameleonnbss.originostoolkit.R.string.dash_settings_failed))
            }
        }
    }

    /**
     * Re-reads the journal, and tells the home-screen components about it: what
     * they display is derived from the journal, the settings values and the
     * access level, so any apply or revert changes them.
     */
    private fun refreshJournal() {
        _state.update {
            it.copy(
                journal = container.engine.journal,
                history = container.engine.modifications(),
                snapshots = container.snapshots.load(),
                // A command that timed out waiting for the helper records its
                // reason there. Mirror it into the UI state right away so the
                // restart link on Home and in Settings is already there when
                // the result dialog closes, instead of after the next resume.
                helperError = container.shellProvider.helperError,
            )
        }
        WidgetUpdater.refreshAll(container.appContext)
        FavoriteTileService.requestRefresh(container.appContext)
    }

    // -- preview -----------------------------------------------------------

    fun previewTweak(tweak: Tweak) {
        // A preview reads nothing from the device, but a malformed action can
        // still make the planner throw. A tap must show a sentence, not close
        // the app.
        val commands = runCatching { container.engine.plan(tweak).map { it.render() } }
            .getOrElse { error ->
                _state.update {
                    it.copy(
                        message = error.message
                            ?: container.appContext.getString(R.string.vm_preview_failed),
                    )
                }
                return
            }
        _state.update {
            it.copy(
                preview = PreviewState(
                    title = tweak.name,
                    commands = commands.ifEmpty {
                        listOf(container.appContext.getString(R.string.vm_preview_needs_value))
                    },
                ),
            )
        }
    }

    fun previewIds(ids: List<String>) {
        val tweaks = container.catalog.resolve(ids)
        val commands = runCatching {
            tweaks.flatMap { tweak ->
                listOf("# ${tweak.id}") + container.engine.plan(tweak).map { it.render() }
            }
        }.getOrElse { error ->
            _state.update {
                it.copy(
                    message = error.message
                        ?: container.appContext.getString(R.string.vm_preview_failed),
                )
            }
            return
        }
        _state.update {
            it.copy(
                preview = PreviewState(
                    title = "${tweaks.size} tweak(s)",
                    commands = commands.ifEmpty {
                        listOf(container.appContext.getString(R.string.vm_preview_nothing))
                    },
                ),
            )
        }
    }

    fun dismissPreview() = _state.update { it.copy(preview = null) }

    fun dismissResult() = _state.update { it.copy(lastResult = null) }

    fun clearMessage() = _state.update { it.copy(message = null, quickUndo = null) }

    /** Adds one completed search to the five-entry history. */
    fun recordSearch(query: String) {
        if (query.trim().length < 2) return
        container.prefs.recordSearch(query)
        _state.update { it.copy(recentSearches = container.prefs.recentSearches()) }
    }

    fun clearSearchHistory() {
        container.prefs.clearRecentSearches()
        _state.update { it.copy(recentSearches = emptyList()) }
    }

    fun dismissCommandOutput() = _state.update { it.copy(commandOutput = null) }

    // -- applying ----------------------------------------------------------

    fun applyTweak(tweak: Tweak, force: Boolean = false) = exclusive {
        try {
            val result = container.engine.apply(tweak, force = force)
            recordFailure(tweak.id, result)
            // A successful, undoable change is one short sentence with an
            // action, not a modal command log. The full log stays available
            // from the result dialog only when there is nothing to undo.
            val undo = result.takeIf { it.ok }?.let { latestQuickUndo(tweak.id) }
            _state.update {
                it.copy(
                    lastResult = if (undo == null) result else null,
                    message = if (undo == null) {
                        it.message
                    } else {
                        container.appContext.getString(
                            if (undo.entry.kind == dev.cameleonnbss.originostoolkit.core.ModificationKind.REAPPLY) {
                                R.string.vm_quick_reapplied
                            } else {
                                R.string.vm_quick_applied
                            },
                            tweak.name,
                        )
                    },
                    quickUndo = undo,
                )
            }
            refreshJournal()
        } catch (error: EngineException) {
            container.failureStore.record(tweak.id, error.message ?: error::class.java.simpleName)
            _state.update { it.copy(message = error.message) }
        }
    }

    fun applyIds(ids: List<String>) = exclusive {
        val tweaks = container.catalog.resolve(ids)
        var combined = TweakResult("profile", "${tweaks.size} tweak(s)")
        var failed = 0
        tweaks.forEach { tweak ->
            // The engine returns its refusal as an error result; it does not
            // throw. Keep every result and count the failures, so a profile run
            // with no Shizuku says so instead of looking half successful.
            val result = runCatching { container.engine.apply(tweak) }.getOrElse { error ->
                container.failureStore.record(
                    tweak.id,
                    error.message ?: error::class.java.simpleName,
                )
                TweakResult(
                    tweakId = tweak.id,
                    name = tweak.name,
                    errors = listOf(error.message ?: error::class.java.simpleName),
                )
            }
            if (result.errors.isNotEmpty()) {
                failed++
                recordFailure(tweak.id, result)
            }
            combined = combined.copy(
                steps = combined.steps + result.steps,
                skipped = combined.skipped + result.skipped,
                errors = combined.errors + result.errors,
                rebootRequired = combined.rebootRequired || result.rebootRequired,
            )
        }
        _state.update {
            it.copy(
                lastResult = if (tweaks.isNotEmpty()) combined else it.lastResult,
                message = if (failed > 0) {
                    container.appContext.getString(R.string.vm_profile_failed, failed, tweaks.size)
                } else if (tweaks.isNotEmpty()) {
                    container.appContext.getString(R.string.vm_profile_applied, tweaks.size)
                } else {
                    null
                },
            )
        }
        refreshJournal()
    }

    fun revertTweak(tweakId: String) = exclusive {
        try {
            val outcome = container.undo.perform(tweakId)
            recordFailure(tweakId, outcome.result)
            val undo = outcome.result.takeIf { it.ok }?.let { latestQuickUndo(tweakId) }
            _state.update {
                it.copy(
                    // A successful undo is a short sentence, not a modal command log.
                    lastResult = if (outcome.result.ok) null else outcome.result,
                    message = outcome.message,
                    quickUndo = undo,
                )
            }
            refreshJournal()
        } catch (error: EngineException) {
            container.failureStore.record(tweakId, error.message ?: error::class.java.simpleName)
            _state.update { it.copy(message = error.message) }
        }
    }

    /**
     * Undoes one row of the dedicated history screen.
     *
     * The row carries its own inverse, so this also works for an older change
     * that has since been followed by another one. The active journal is
     * synchronised by the engine after the write.
     */
    fun undoModification(entry: Modification, offerQuickUndo: Boolean = true) = exclusive {
        val outcome = container.engine.undoModification(
            entry = entry,
            tweak = container.catalog.tweak(entry.tweakId),
        )
        recordFailure(entry.tweakId, outcome)
        val undo = if (offerQuickUndo && outcome.ok) latestQuickUndo(entry.tweakId) else null
        _state.update {
            it.copy(
                lastResult = if (outcome.ok) null else outcome,
                message = if (outcome.ok) {
                    container.appContext.getString(R.string.journal_undo_ok, entry.tweakName)
                } else {
                    outcome.errors.firstOrNull()
                },
                quickUndo = undo,
            )
        }
        refreshJournal()
    }

    /**
     * The Annuler action in the bottom bar. It undoes exactly the row that
     * produced the message, not the newest row of the whole journal.
     */
    fun undoQuick(entry: Modification) = undoModification(entry, offerQuickUndo = false)

    /** Restores a whole saved configuration, not one history row. */
    fun restoreSnapshot(snapshot: ConfigSnapshot) = exclusive {
        val result = container.engine.restoreSnapshot(snapshot, container.catalog)
        if (result.ok) {
            // The engine just wrote "Avant Tout restaurer" as the newest safety
            // point. Its id is all the notification action needs later.
            val before = container.snapshots.load()
                .firstOrNull { it.label == "Avant Tout restaurer" }
            RestoreNotification.show(container.appContext, snapshot, before?.id)
        }
        _state.update {
            it.copy(
                lastResult = null,
                message = if (result.ok) {
                    container.appContext.getString(
                        R.string.journal_restore_ok,
                        snapshot.entries.size,
                    )
                } else {
                    result.errors.firstOrNull()
                },
                quickUndo = null,
            )
        }
        refreshJournal()
    }

    private fun latestQuickUndo(tweakId: String): QuickUndo? =
        container.engine.modifications()
            .firstOrNull { it.tweakId == tweakId && it.undoActions.isNotEmpty() }
            ?.let(::QuickUndo)

    fun revertAll() = exclusive {
        val results = container.engine.revertAll()
        results.filter { !it.ok }.forEach { recordFailure(it.tweakId, it) }
        val failed = results.count { !it.ok }
        _state.update {
            it.copy(
                lastResult = results.firstOrNull(),
                message = when {
                    results.isEmpty() -> container.appContext.getString(R.string.vm_revert_empty)
                    // A revert that failed used to be dropped on the floor, so
                    // the app claimed a clean undo it had not performed.
                    failed == 0 -> container.appContext.getString(
                        R.string.vm_revert_done,
                        results.size,
                    )
                    else -> container.appContext.getString(
                        R.string.vm_revert_partial,
                        results.size - failed,
                        results.size,
                        failed,
                    )
                },
            )
        }
        refreshJournal()
    }

    /**
     * Applies one animation scale to all three Android scales.
     *
     * Whichever animation entry was applied before is reverted first: the
     * engine snapshots the *current* values as the inverse, so writing on top of
     * a previous choice would journal `0.5` as if it were the factory value and
     * lose the real one.
     */
    fun setAnimationScale(scale: Float) = exclusive {
        (listOf(AnimationScale.TWEAK_ID) + AnimationScale.CATALOG_IDS).forEach { id ->
            if (container.engine.isApplied(id)) {
                runCatching { container.engine.revert(container.catalog.tweak(id), id) }
            }
        }
        val tweak = AnimationScale.tweakFor(scale)
        val result = container.engine.apply(tweak)
        _state.update {
            it.copy(
                lastResult = result,
                animationScale = AnimationScale.read(container.appContext),
                message = if (result.ok) {
                    container.appContext.getString(
                        R.string.vm_animation_applied,
                        AnimationScale.label(scale),
                    )
                } else {
                    result.errors.firstOrNull()
                        ?: container.appContext.getString(R.string.vm_animation_failed)
                },
            )
        }
        refreshJournal()
    }

    /**
     * Pins the panel to one rate, or releases it when [hz] is null.
     *
     * The catalog's `force-max-refresh-rate` writes the same two keys, so it is
     * reverted first: writing a lock on top of it would journal the forced value
     * as if it were the phone's own, and "unlock" would then restore 144 Hz.
     */
    fun lockFrameRate(hz: Int?) = exclusive {
        (listOf(FrameLock.TWEAK_ID) + FrameLock.MAX_TWEAK_ID).forEach { id ->
            if (container.engine.isApplied(id)) {
                runCatching { container.engine.revert(container.catalog.tweak(id), id) }
            }
        }
        val result = if (hz == null || hz <= 0) {
            container.prefs.frameLockHz = 0
            _state.update { it.copy(frameLockHz = 0) }
            null
        } else {
            val applied = container.engine.apply(FrameLock.tweakFor(hz))
            container.prefs.frameLockHz = hz
            _state.update { it.copy(frameLockHz = hz) }
            applied
        }
        _state.update {
            it.copy(
                lastResult = result ?: it.lastResult,
                frameLockHz = container.prefs.frameLockHz,
                message = if (hz == null || hz <= 0) {
                    container.appContext.getString(R.string.vm_lock_released)
                } else {
                    container.appContext.getString(R.string.vm_lock_pinned, hz)
                },
            )
        }
        refreshJournal()
        readIntoState()
    }

    // -- console -----------------------------------------------------------

    /**
     * Runs one command through the same runner the tweaks use and keeps the
     * transcript, including after a restart.
     *
     * `adb shell ` is stripped because half the commands people copy out of a
     * guide start with it, and pasting one into the field should just work.
     */
    fun runConsoleCommand(raw: String) = background {
        executeConsole(raw)
    }

    /**
     * Reconnects Shizuku, then runs the failed command again.
     *
     * The reconnect is bounded by the shell's own helper timeout. If Shizuku is
     * still off, the new run records that fact and leaves the recovery panel in
     * place; nothing blocks the main thread and nothing throws.
     */
    fun retryConsoleCommand(raw: String) = background {
        refreshShizukuConnection()
        executeConsole(raw)
    }

    /** Refreshes the binder and asks for permission when Shizuku is alive. */
    private fun refreshShizukuConnection() {
        ShizukuBridge.refresh()
        val current = ShizukuBridge.state.value
        when {
            current.ready -> container.shellProvider.connect()
            current.binderAlive -> ShizukuBridge.requestPermission(REQUEST_CODE)
        }
        _state.update { it.copy(shizuku = ShizukuBridge.state.value) }
    }

    /** Retry for a screen that is only missing Shizuku, with no command to rerun. */
    fun retryShizuku() {
        refreshShizukuConnection()
        _state.update { it.copy(runnerLabel = container.shell.label) }
    }

    /**
     * The Diagnostic screen's reconnect: re-read the binder, ask for permission
     * when needed, then rebuild the user-service helper once. Runs off the main
     * thread because a cold helper can take several seconds.
     */
    fun reconnectShizuku() = background {
        ShizukuBridge.refresh()
        val current = ShizukuBridge.state.value
        if (!current.binderAlive) {
            _state.update { it.copy(message = container.appContext.getString(R.string.diag_reconnect_off)) }
            return@background
        }
        if (!current.permissionGranted) {
            ShizukuBridge.requestPermission(REQUEST_CODE)
        }
        val helper = container.shellProvider.restartHelper()
        _state.update {
            it.copy(
                shizuku = ShizukuBridge.state.value,
                helperError = container.shellProvider.helperError,
                runnerLabel = container.shell.label,
                accessLevel = container.accessLevel,
                writeSettingsGranted = container.writeSettingsGranted(),
                message = container.appContext.getString(
                    if (helper) R.string.diag_reconnect_ok else R.string.diag_reconnect_failed,
                ),
            )
        }
    }

    private fun executeConsole(raw: String) {
        val command = raw.trim()
            .removePrefix("adb shell ")
            .removePrefix("adb ")
            .trim()
        if (command.isEmpty()) return

        val started = System.nanoTime()
        val result = runCatching { container.shell.exec(command) }.getOrElse { error ->
            // A runner that throws still has to leave a row behind, with the
            // real exception and a failure code, instead of an empty screen.
            ShellResult(
                command = command,
                stderr = error.message ?: error::class.java.simpleName,
                code = 127,
            )
        }
        val durationMs = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0L)
        val entry = ConsoleRun(
            command = command,
            stdout = result.stdout.trim(),
            stderr = result.stderr.trim(),
            exitCode = result.code,
            durationMs = durationMs,
            atMillis = System.currentTimeMillis(),
        )
        // Compute and persist once, outside `update`: its block can run more
        // than once under contention, and a side effect there is a bug waiting
        // to happen. Commands are serialised anyway, so nothing is lost.
        val history = (_state.value.console + entry).takeLast(ConsoleLog.MAX_ENTRIES)
        container.prefs.consoleHistory = history
        _state.update {
            it.copy(
                console = history,
                helperError = container.shellProvider.helperError,
            )
        }
    }

    fun clearConsole() {
        container.prefs.clearConsoleHistory()
        _state.update {
            it.copy(
                console = emptyList(),
                message = container.appContext.getString(R.string.vm_console_cleared),
            )
        }
    }

    // -- selection files ---------------------------------------------------

    /**
     * Applies the ids from an imported selection and reports every one.
     *
     * Unlike a catalog profile, a selection is expected to match the exporting
     * phone. Missing access and failed writes are kept as refusals, not hidden
     * in one snackbar.
     */
    fun importSelection(ids: List<String>) = exclusive {
        val report = SelectionTransfer.apply(
            profile = ProfileFileCodec.selection(ids),
            catalog = container.catalog,
            canRun = { container.engine.canRun(it) },
            isApplied = { container.engine.isApplied(it) },
            run = { container.engine.apply(it) },
        )
        report.refused.forEach { item ->
            container.failureStore.record(item.id, item.detail ?: item.note?.name.orEmpty())
        }
        _state.update { it.copy(selectionReport = report) }
        refreshJournal()
        readIntoState()
    }

    fun dismissSelectionReport() = _state.update { it.copy(selectionReport = null) }

    /**
     * Drops a stuck shell helper and starts a fresh one.
     *
     * Shizuku's bind is asynchronous, and a helper that never calls back used to
     * leave the client waiting with no way out but a restart — the dead end
     * issue #12 reported. It is a button now.
     */
    fun retryHelper() = background {
        val started = container.shellProvider.restartHelper()
        _state.update {
            it.copy(
                helperError = container.shellProvider.helperError,
                runnerLabel = container.shell.label,
                accessLevel = container.accessLevel,
                writeSettingsGranted = container.writeSettingsGranted(),
                message = container.appContext.getString(
                    if (started) R.string.vm_helper_restarted else R.string.vm_helper_failed,
                ),
            )
        }
    }

    /**
     * Reachable even when the UI is unusable: factory display metrics first,
     * then every journaled change.
     */
    fun panicReset() = exclusive {
        val results = container.engine.panicReset()
        results.filter { !it.ok }.forEach { recordFailure(it.tweakId, it) }
        val reverted = results.drop(1).count { it.ok }
        val failed = results.count { !it.ok }
        _state.update {
            it.copy(
                lastResult = results.firstOrNull(),
                message = container.appContext.getString(
                    if (failed > 0) R.string.vm_panic_done_partial else R.string.vm_panic_done,
                    reverted,
                    failed,
                ),
            )
        }
        refreshJournal()
        readIntoState()
    }

    fun verifyTweak(tweak: Tweak) = background {
        val applied = container.engine.status(tweak)
        val verdict = container.appContext.getString(
            when (applied) {
                true -> R.string.vm_verdict_applied
                false -> R.string.vm_verdict_not_applied
                null -> R.string.vm_verdict_no_state
            },
        )
        _state.update {
            it.copy(message = container.appContext.getString(R.string.vm_verdict, tweak.name, verdict))
        }
    }

    // -- packages ----------------------------------------------------------

    fun loadApps() = background {
        val apps = container.installedApps()
        _state.update { it.copy(apps = apps) }
    }

    /**
     * Fills the debloat list.
     *
     * The app enumerates packages itself (QUERY_ALL_PACKAGES), so this works with
     * Shizuku switched off — the shell is only preferred when it is up, because
     * `pm list packages` is the definition system settings reads. Before this,
     * an empty list was indistinguishable from "Shizuku is not running".
     */
    fun loadPackages() = background {
        val local = container.installedPackages()
        val localInstalled = local.map { it.packageName }.toSet()
        val localDisabled = local.filterNot { it.enabled }.map { it.packageName }.toSet()

        val shellInstalled = if (container.shell.level.covers(AccessLevel.SHELL)) {
            container.shell.exec("pm list packages").stdout.toPackageSet()
        } else {
            emptySet()
        }

        val installed = shellInstalled.ifEmpty { localInstalled }
        val disabled = if (shellInstalled.isNotEmpty()) {
            container.shell.exec("pm list packages -d").stdout.toPackageSet()
        } else {
            localDisabled
        }

        _state.update {
            it.copy(
                installed = installed,
                disabled = disabled,
                packageLabels = local.associate { entry -> entry.packageName to entry.label },
                packagesLoaded = installed.isNotEmpty(),
                packagesViaShell = shellInstalled.isNotEmpty(),
                message = if (installed.isEmpty()) {
                    container.appContext.getString(R.string.vm_packages_empty)
                } else {
                    null
                },
            )
        }
    }

    fun setPackageEnabled(packageName: String, enabled: Boolean) = exclusive {
        val command = if (enabled) {
            "pm enable --user 0 $packageName"
        } else {
            "pm disable-user --user 0 $packageName"
        }
        val result = container.shell.exec(command)
        _state.update { current ->
            val disabled = current.disabled.toMutableSet()
            if (result.ok) {
                if (enabled) disabled.remove(packageName) else disabled.add(packageName)
            }
            current.copy(
                disabled = disabled,
                helperError = container.shellProvider.helperError,
                message = if (result.ok) {
                    container.appContext.getString(
                        if (enabled) R.string.vm_package_enabled else R.string.vm_package_disabled,
                        packageName,
                    )
                } else {
                    // An empty stderr used to leave the switch in place with no
                    // explanation. Name the missing access instead.
                    result.output.ifBlank {
                        container.appContext.getString(R.string.vm_needs_shell)
                    }
                },
            )
        }
    }

    /**
     * Samples the real compositor timings for whatever is in front.
     *
     * `dumpsys SurfaceFlinger --latency` without a layer name returns the
     * statistics of some arbitrary layer — usually a system one — which is why
     * the previous version of this function showed a plausible but meaningless
     * number. It now resolves the foreground app to its own surface first.
     */
    fun sampleSurfaceFlinger() = background {
        val shell = container.shell
        if (!shell.level.covers(AccessLevel.SHELL)) {
            _state.update {
                it.copy(
                    commandOutput = "Reading real frame timings needs the shell user " +
                        "(Shizuku or adb): only uid 2000 may ask SurfaceFlinger for its " +
                        "present timestamps.\n\nEverything else in the toolkit still works " +
                        "without Shizuku.",
                )
            }
            return@background
        }

        val activity = shell.exec("dumpsys activity activities").stdout
        val foreground = FpsSampler.foregroundPackage(activity)
            ?: FpsSampler.foregroundPackageFromWindow(shell.exec("dumpsys window").stdout)
        if (foreground == null) {
            // Both dumps came back unparseable. Say what that means and what to
            // do about it, instead of the dead end this used to be.
            _state.update {
                it.copy(
                    commandOutput = "The system would not say which app is in front — both " +
                        "dumps (activity, window) came back empty or summarised. That usually " +
                        "means Shizuku is not really running, or OriginOS filtered the output.\n\n" +
                        "Try, in order:\n" +
                        "1. open Shizuku and make sure it says \"running\" (wireless debugging " +
                        "survives until reboot, not past it);\n" +
                        "2. come back here and tap again — a half-started Shizuku answers " +
                        "with empty dumps;\n" +
                        "3. if it still fails, the Home tab shows exactly what the app sees, " +
                        "and the per-app refresh watcher keeps working without this meter.",
                )
            }
            return@background
        }

        val layer = FpsSampler.chooseLayer(shell.exec("dumpsys SurfaceFlinger --list").stdout, foreground)
        if (layer == null) {
            _state.update {
                it.copy(
                    commandOutput = "$foreground has no SurfaceFlinger layer right now " +
                        "(it may not be drawing, or this build hides its layers).",
                )
            }
            return@background
        }

        val raw = shell.exec("dumpsys SurfaceFlinger --latency '$layer'").stdout
        val timings = FpsSampler.parseLatency(raw)
        _state.update {
            it.copy(
                commandOutput = if (timings.isEmpty) {
                    "$layer reported no presented frames. Some OriginOS builds restrict " +
                        "SurfaceFlinger statistics: the output was\n\n" + raw.take(600)
                } else {
                    buildString {
                        appendLine("foreground app : $foreground")
                        appendLine("layer          : $layer")
                        appendLine()
                        appendLine("frames sampled : ${timings.frames}")
                        appendLine("window         : %.2f s".format(timings.spanSeconds ?: 0.0))
                        appendLine("frame rate     : %.1f fps".format(timings.fps ?: 0.0))
                        timings.onePercentLowFps?.let {
                            appendLine("1%% low         : %.1f fps".format(it))
                        }
                        timings.refreshRateFromPeriod?.let {
                            appendLine("panel period   : %.1f Hz".format(it))
                        }
                        append("\nThese are present timestamps from the display pipeline, not ")
                        append("vsync callbacks, so they include frames the app dropped.")
                    }
                },
            )
        }
    }

    // -- settings ----------------------------------------------------------

    fun setExperimental(enabled: Boolean) = background {
        container.prefs.experimentalEnabled = enabled
        _state.update { it.copy(experimentalEnabled = enabled) }
    }

    fun setAdvancedMode(enabled: Boolean) = background {
        container.prefs.advancedMode = enabled
        _state.update { it.copy(advancedMode = enabled) }
    }

    fun setVerifiedOnly(enabled: Boolean) = background {
        container.prefs.verifiedOnly = enabled
        _state.update { it.copy(verifiedOnly = enabled) }
    }

    fun setDefaultRefreshRate(rate: Int) = background {
        container.prefs.defaultRefreshRate = rate
        _state.update {
            it.copy(
                defaultRefreshRate = rate,
                message = container.appContext.getString(R.string.vm_default_rate, rate),
            )
        }
    }

    fun setPerAppRate(packageName: String, rate: Int?) = background {
        container.prefs.setPerAppRate(packageName, rate)
        _state.update {
            it.copy(
                perAppRates = container.prefs.perAppRates(),
                message = container.appContext.getString(
                    if (rate == null) R.string.vm_per_app_cleared else R.string.vm_per_app_rate,
                    packageName,
                ),
            )
        }
    }

    fun clearPerAppRates() = background {
        container.prefs.clearPerAppRates()
        _state.update {
            it.copy(
                perAppRates = emptyMap(),
                message = container.appContext.getString(R.string.vm_rates_cleared),
            )
        }
    }

    fun toggleOverlay(): Boolean {
        val enable = !_state.value.overlayEnabled
        if (enable) {
            if (!SpecialAccess.canDrawOverlays(container.appContext)) {
                _state.update {
                    it.copy(message = container.appContext.getString(R.string.vm_need_overlay))
                }
                return false
            }
            FpsOverlayService.start(container.appContext)
        } else {
            FpsOverlayService.stop(container.appContext)
        }
        container.prefs.overlayEnabled = enable
        _state.update {
            it.copy(
                overlayEnabled = enable,
                message = container.appContext.getString(
                    if (enable) R.string.vm_overlay_on else R.string.vm_overlay_off,
                ),
            )
        }
        return true
    }

    fun toggleWatcher(): Boolean {
        val enable = !_state.value.watcherEnabled
        if (enable) {
            if (!SpecialAccess.hasUsageAccess(container.appContext)) {
                _state.update {
                    it.copy(message = container.appContext.getString(R.string.vm_need_usage))
                }
                return false
            }
            if (!_state.value.canWrite) {
                _state.update {
                    it.copy(
                        message = container.appContext.getString(R.string.vm_watcher_needs_settings),
                    )
                }
                return false
            }
            PerAppRefreshService.start(container.appContext)
        } else {
            PerAppRefreshService.stop(container.appContext)
        }
        container.prefs.refreshWatcherEnabled = enable
        _state.update {
            it.copy(
                watcherEnabled = enable,
                message = container.appContext.getString(
                    if (enable) R.string.vm_watcher_on else R.string.vm_watcher_off,
                ),
            )
        }
        return true
    }

    // -- backup ------------------------------------------------------------

    /** The backup as JSON text, built from the choices in the stores right now. */
    fun exportBackup(): String = container.backup.export(BuildConfig.VERSION_NAME)

    /**
     * Applies a backup that the caller already read from the system picker.
     *
     * The report becomes one sentence of the user's language here, so the screen
     * only has to show `state.message` like it does for every other action.
     */
    fun restoreBackup(raw: String) = importConfig(raw)

    /**
     * Restores a config and shows what the file actually contained.
     *
     * The preview is computed before the write, so the recognised / unknown /
     * ignored report is not reconstructed from the merged journal afterwards
     * (which would call every already-present row "ignored").
     */
    fun importConfig(raw: String) = exclusive {
        val preview = container.backup.inspect(
            raw = raw,
            knownTweakIds = container.catalog.tweaks.map { it.id }.toSet(),
        )
        val report = container.backup.restore(raw)
        reconcileWatcher(report.watcherEnabled)
        readIntoState()
        if (report.ok) {
            WidgetUpdater.refreshAll(container.appContext)
            FavoriteTileService.requestRefresh(container.appContext)
        }
        _state.update {
            it.copy(
                importReport = preview,
                message = restoreMessage(report),
                restoreRestartPending = it.restoreRestartPending || report.restartRequired,
            )
        }
    }

    /** Acknowledges the recreate request that follows a restore of look or language. */
    fun consumeRestoreRestart() = _state.update { it.copy(restoreRestartPending = false) }

    fun dismissImportReport() = _state.update { it.copy(importReport = null) }

    /**
     * Makes the watcher agree with the switch a backup carried.
     *
     * Restoring "on" when the process is not running would repeat the lie 1.8.8
     * removed, so the service is started when access allows it and the switch is
     * cleared when it does not.
     */
    private fun reconcileWatcher(enabled: Boolean?) {
        if (enabled == null) return
        if (!enabled) {
            PerAppRefreshService.stop(container.appContext)
            return
        }
        val usable = SpecialAccess.hasUsageAccess(container.appContext) && _state.value.canWrite
        if (usable) {
            PerAppRefreshService.start(container.appContext)
        } else {
            container.prefs.refreshWatcherEnabled = false
        }
    }

    private fun restoreMessage(report: RestoreReport): String {
        val context = container.appContext
        return when (report.reason) {
            null -> context.getString(
                R.string.backup_restore_ok,
                report.preferences,
                report.appRates,
                report.journalRows,
            )
            BackupCodec.Reason.NOT_JSON -> context.getString(R.string.backup_restore_not_json)
            BackupCodec.Reason.NOT_A_BACKUP -> context.getString(R.string.backup_restore_not_ours)
            BackupCodec.Reason.TOO_NEW -> context.getString(R.string.backup_restore_too_new)
        }
    }

    // -- update banner -----------------------------------------------------

    /**
     * Reads the latest release once, without blocking the dashboard. A missing
     * network or a failed read stays silent; a newer release becomes a small
     * banner with a link. Nothing is downloaded.
     */
    fun checkForUpdateBanner() {
        if (updateCheckStarted) return
        updateCheckStarted = true
        viewModelScope.launch {
            val banner = UpdateBanner.from(
                UpdateChecker.check(BuildConfig.VERSION_NAME),
                BuildConfig.VERSION_NAME,
            )
            if (banner != null) _state.update { it.copy(updateBanner = banner) }
        }
    }

    fun dismissUpdateBanner() = _state.update { it.copy(updateBanner = null) }

    // -- diagnostics -------------------------------------------------------

    /** Values the Diagnostic screen shows, read live on every open. */
    fun diagnosticStatus(): DiagnosticStatus = DiagnosticStatus(
        helper = ShizukuBridge.state.value,
        helperVersion = ShizukuBridge.managerVersion(),
        helperUid = ShizukuBridge.managerUid(),
        helperError = _state.value.helperError ?: container.shellProvider.helperError,
        appVersion = BuildConfig.VERSION_NAME,
        appVersionCode = BuildConfig.VERSION_CODE,
        androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { "unknown" },
        sdk = Build.VERSION.SDK_INT,
        language = container.prefs.languageTag,
        accessLevel = _state.value.accessLevel,
        writeSettingsGranted = _state.value.writeSettingsGranted,
        permissions = DiagnosticPermissions(
            writeSettings = container.writeSettingsGranted(),
            usageAccess = SpecialAccess.hasUsageAccess(container.appContext),
            overlay = SpecialAccess.canDrawOverlays(container.appContext),
            notificationAccess = SpecialAccess.hasNotificationAccess(container.appContext),
        ),
    )

    /**
     * The text the Settings screen copies into a GitHub issue.
     *
     * The device snapshot comes from the last read rather than a new shell
     * round trip: the button sits on a page that has already loaded it, and one
     * tap must stay one quick tap. Every grant is read live, because a switch
     * flipped in Android Settings since the last refresh is exactly the kind of
     * fact a bug report needs.
     */
    fun diagnosticReport(): String {
        val status = diagnosticStatus()
        return Diagnostics.build(
        DiagnosticInput(
            appVersion = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm z", Locale.US).format(Date()),
            device = _state.value.snapshot ?: DeviceSnapshot(),
            currentHz = _state.value.currentRefreshRate ?: container.currentRefreshRate(),
            supportedHz = _state.value.supportedRates.ifEmpty {
                container.supportedRefreshRates()
            },
            shizuku = status.helper,
            runner = _state.value.runnerLabel,
            level = _state.value.accessLevel,
            helperVersion = status.helperVersion,
            helperStart = status.startMethodReport,
            helperError = _state.value.helperError,
            writeSettings = _state.value.writeSettingsGranted,
            usageAccess = SpecialAccess.hasUsageAccess(container.appContext),
            overlayAccess = SpecialAccess.canDrawOverlays(container.appContext),
            notificationAccess = SpecialAccess.hasNotificationAccess(container.appContext),
            preferences = container.backup.currentPreferences(),
            overlayEnabled = container.prefs.overlayEnabled,
            frameLockHz = container.prefs.frameLockHz,
            perAppRates = container.prefs.perAppRates(),
            journal = container.engine.journal,
            failures = container.failureStore.load(),
        ),
        )
    }

    private fun recordFailure(tweakId: String, result: TweakResult) {
        result.errors.firstOrNull()?.let { container.failureStore.record(tweakId, it) }
    }

    /** Shows one localised sentence in the snackbar. */
    fun note(@StringRes id: Int) {
        _state.update { it.copy(message = container.appContext.getString(id), quickUndo = null) }
    }

    // -- plumbing ----------------------------------------------------------

    /**
     * Runs one unit of work off the main thread, and only one at a time.
     *
     * Every command here goes through the same single-connection shell helper,
     * so a second apply issued while the first is running races it for the same
     * binder — and the journal ends up with an entry that does not describe what
     * the device actually did. Callers that can change state use [exclusive] to
     * refuse politely instead; this guard is the last line of defence.
     */
    private fun background(block: suspend () -> Unit) {
        if (!work.tryAcquire()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(message = error.message ?: error::class.java.simpleName) }
            } finally {
                work.release()
                _state.update { it.copy(busy = false) }
            }
        }
    }

    /**
     * Like [background], but tells the user why nothing happened when something
     * else is already in flight, instead of silently dropping the tap.
     *
     * Reserved for work that changes the device or the journal — applying,
     * reverting, enabling a package. Reads stay on plain [background]: queueing
     * two refreshes behind each other is harmless and keeps the screen fresh.
     */
    private fun exclusive(block: suspend () -> Unit) {
        // A one-permit semaphore: zero permits left means the previous action
        // is still running.
        if (work.availablePermits() == 0) {
            _state.update {
                it.copy(message = container.appContext.getString(R.string.vm_busy))
            }
            return
        }
        background(block)
    }

    private fun String.toPackageSet(): Set<String> = lineSequence()
        .map { it.trim() }
        .filter { it.startsWith("package:") }
        .map { it.removePrefix("package:").substringBefore(" ") }
        .filter { it.isNotBlank() }
        .toSet()

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ToolkitViewModel(container) as T
    }

    companion object {
        const val REQUEST_CODE = 4711
    }
}
