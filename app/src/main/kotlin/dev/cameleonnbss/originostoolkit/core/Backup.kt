package dev.cameleonnbss.originostoolkit.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * One backup file, as data.
 *
 * Every field is nullable on purpose. `null` means "this file does not mention
 * it", which is not the same as "false" or "empty": a backup written by an older
 * build has no island field, and restoring it must not switch the island off.
 */
data class Backup(
    val appVersion: String = "",
    val exportedAt: String = "",
    val preferences: BackupPreferences = BackupPreferences(),
    val perAppRates: Map<String, Int>? = null,
    val journal: List<JournalEntry>? = null,
)

/**
 * The settings part of a backup.
 *
 * Device state is not here. A pinned refresh rate, a disabled package or an
 * animation scale live in the system settings namespace; the journal records how
 * to undo those. What a wipe destroys is this file: choices this app kept for
 * itself.
 */
data class BackupPreferences(
    val experimentalEnabled: Boolean? = null,
    val verifiedOnly: Boolean? = null,
    val advancedMode: Boolean? = null,
    val defaultRefreshRate: Int? = null,
    val lastRefreshTargetHz: Int? = null,
    val languageTag: String? = null,
    val themeStyle: String? = null,
    val themeMode: String? = null,
    val highContrast: Boolean? = null,
    val iconStyle: String? = null,
    val dismissedSuggestions: Set<String>? = null,
    val islandRecastEnabled: Boolean? = null,
    val islandApps: List<String>? = null,
    val islandTemplates: Map<String, Int>? = null,
    val refreshWatcherEnabled: Boolean? = null,
)

/**
 * The backup file format, read and written without Android.
 *
 * The format is versioned, and the reader is deliberately more forgiving than
 * the writer:
 *
 * - a file with no `version` key reads as version 0, the oldest layout;
 * - unknown keys are ignored, and so is a value of the wrong type;
 * - a section that is absent stays absent, so a restore only touches what the
 *   file actually carries;
 * - a file written by a *newer* build is refused, not half-read: guessing what
 *   a future field means is how a restore corrupts something.
 *
 * Everything here is pure Kotlin, so the rules are pinned by JVM tests.
 */
object BackupCodec {

    /** Marks the file as ours. A JSON file without it is not a backup. */
    const val FORMAT = "originos-toolkit-backup"

    /** Bumped only when a reader must behave differently. */
    const val CURRENT_VERSION = 1

    /** Why a file was refused. The UI turns each one into a sentence. */
    enum class Reason { NOT_JSON, NOT_A_BACKUP, TOO_NEW }

    sealed interface Result {
        data class Ok(val sourceVersion: Int, val backup: Backup, val skippedJournalEntries: Int) : Result
        data class Failed(val reason: Reason) : Result
    }

    // -- writing -----------------------------------------------------------

    fun encode(backup: Backup): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", CURRENT_VERSION)
        root.put("app", backup.appVersion)
        root.put("exportedAt", backup.exportedAt)
        root.put("preferences", encodePreferences(backup.preferences))
        backup.perAppRates?.let { rates ->
            val json = JSONObject()
            rates.forEach { (packageName, hz) -> json.put(packageName, hz) }
            root.put("perAppRates", json)
        }
        backup.journal?.let { entries ->
            val array = JSONArray()
            entries.forEach { array.put(it.toJson()) }
            root.put("journal", array)
        }
        return root.toString(2)
    }

    private fun encodePreferences(preferences: BackupPreferences): JSONObject {
        val json = JSONObject()
        preferences.experimentalEnabled?.let { json.put("experimentalEnabled", it) }
        preferences.verifiedOnly?.let { json.put("verifiedOnly", it) }
        preferences.advancedMode?.let { json.put("advancedMode", it) }
        preferences.defaultRefreshRate?.let { json.put("defaultRefreshRate", it) }
        preferences.lastRefreshTargetHz?.let { json.put("lastRefreshTargetHz", it) }
        preferences.languageTag?.let { json.put("languageTag", it) }
        preferences.themeStyle?.let { json.put("themeStyle", it) }
        preferences.themeMode?.let { json.put("themeMode", it) }
        preferences.highContrast?.let { json.put("highContrast", it) }
        preferences.iconStyle?.let { json.put("iconStyle", it) }
        preferences.dismissedSuggestions?.let { ids ->
            json.put("dismissedSuggestions", JSONArray(ids.toList().sorted()))
        }
        preferences.islandRecastEnabled?.let { json.put("islandRecastEnabled", it) }
        preferences.islandApps?.let { apps -> json.put("islandApps", JSONArray(apps)) }
        preferences.islandTemplates?.let { templates ->
            val map = JSONObject()
            templates.forEach { (packageName, id) -> map.put(packageName, id) }
            json.put("islandTemplates", map)
        }
        preferences.refreshWatcherEnabled?.let { json.put("refreshWatcherEnabled", it) }
        return json
    }

    // -- reading -----------------------------------------------------------

    fun decode(raw: String): Result {
        val root = runCatching { JSONObject(raw) }.getOrNull()
            ?: return Result.Failed(Reason.NOT_JSON)

        if (root.stringOrNull("format") != FORMAT) return Result.Failed(Reason.NOT_A_BACKUP)

        // No version at all is version 0: the first layout, before the field
        // existed. Its sections are read by the same tolerant code below.
        val version = root.intOrNull("version") ?: 0
        if (version > CURRENT_VERSION) return Result.Failed(Reason.TOO_NEW)

        val preferences = root.optJSONObject("preferences")?.let(::decodePreferences)
            ?: BackupPreferences()

        val journalDocument = root.optJSONArray("journal")
        var skipped = 0
        val journal: List<JournalEntry>? = journalDocument?.let { array ->
            (0 until array.length()).mapNotNull<Int, JournalEntry> { index ->
                val entry = array.optJSONObject(index)
                val decoded = entry?.let { runCatching { JournalEntry.fromJson(it) }.getOrNull() }
                if (decoded == null) {
                    skipped++
                    null
                } else {
                    decoded
                }
            }
        }

        return Result.Ok(
            sourceVersion = version,
            backup = Backup(
                appVersion = root.stringOrNull("app").orEmpty(),
                exportedAt = root.stringOrNull("exportedAt").orEmpty(),
                preferences = preferences,
                perAppRates = root.optJSONObject("perAppRates")?.let(::decodeRates),
                journal = journal,
            ),
            skippedJournalEntries = skipped,
        )
    }

    private fun decodePreferences(json: JSONObject) = BackupPreferences(
        experimentalEnabled = json.booleanOrNull("experimentalEnabled"),
        verifiedOnly = json.booleanOrNull("verifiedOnly"),
        advancedMode = json.booleanOrNull("advancedMode"),
        defaultRefreshRate = json.rateOrNull("defaultRefreshRate"),
        lastRefreshTargetHz = json.rateOrNull("lastRefreshTargetHz"),
        languageTag = json.stringOrNull("languageTag"),
        themeStyle = json.stringOrNull("themeStyle"),
        themeMode = json.stringOrNull("themeMode"),
        highContrast = json.booleanOrNull("highContrast"),
        iconStyle = json.stringOrNull("iconStyle"),
        dismissedSuggestions = json.stringList("dismissedSuggestions")?.toSet(),
        islandRecastEnabled = json.booleanOrNull("islandRecastEnabled"),
        islandApps = json.stringList("islandApps"),
        islandTemplates = json.optJSONObject("islandTemplates")?.let(::decodeRates),
        refreshWatcherEnabled = json.booleanOrNull("refreshWatcherEnabled"),
    )

    /** package name -> Hz, with nonsense values dropped rather than applied. */
    private fun decodeRates(json: JSONObject): Map<String, Int> {
        val rates = LinkedHashMap<String, Int>()
        json.keys().forEach { packageName ->
            val hz = (json.opt(packageName) as? Number)?.toInt() ?: return@forEach
            if (packageName.isNotBlank() && hz in 1..1000) rates[packageName] = hz
        }
        return rates
    }

    // -- tolerant reads ----------------------------------------------------

    private fun JSONObject.booleanOrNull(key: String): Boolean? = when (val value = opt(key)) {
        is Boolean -> value
        is String -> value.toBooleanStrictOrNull()
        else -> null
    }

    private fun JSONObject.intOrNull(key: String): Int? = when (val value = opt(key)) {
        is Number -> value.toInt()
        is String -> value.toIntOrNull()
        else -> null
    }

    private fun JSONObject.rateOrNull(key: String): Int? = intOrNull(key)?.takeIf { it in 1..1000 }

    private fun JSONObject.stringOrNull(key: String): String? =
        (opt(key) as? String)?.takeIf { it.isNotBlank() }

    private fun JSONObject.stringList(key: String): List<String>? {
        val array = optJSONArray(key) ?: return null
        return (0 until array.length()).mapNotNull { index ->
            (array.opt(index) as? String)?.takeIf { it.isNotBlank() }
        }
    }
}

/**
 * What one restore changed, as data so the UI can say it in three languages.
 */
/**
 * The import preview: which tweak ids in the file the catalog knows, which it
 * does not, and which rows were ignored (malformed, or the same id twice).
 *
 * This is separate from [RestoreReport] because it answers a question before
 * anything is written, so the confirmation can tell the truth up front.
 */
data class ConfigImportPreview(
    val reason: BackupCodec.Reason? = null,
    val sourceVersion: Int = BackupCodec.CURRENT_VERSION,
    val recognized: List<String> = emptyList(),
    val unknown: List<String> = emptyList(),
    val ignored: List<String> = emptyList(),
    val skippedRows: Int = 0,
) {
    val ok: Boolean get() = reason == null
}

data class RestoreReport(
    val reason: BackupCodec.Reason? = null,
    val sourceVersion: Int = BackupCodec.CURRENT_VERSION,
    val preferences: Int = 0,
    val appRates: Int = 0,
    val journalRows: Int = 0,
    val skippedJournalRows: Int = 0,
    /** The watcher switch the file carried, or `null` when it said nothing. */
    val watcherEnabled: Boolean? = null,
    /** True when the restore changed the look, the language or the launcher icon. */
    val restartRequired: Boolean = false,
) {
    val ok: Boolean get() = reason == null
}

/**
 * Glue between the file and the two stores. Small by design: the rules that
 * must not be wrong live in [BackupCodec].
 *
 * A restore never deletes. Preferences named in the file replace the current
 * value, app rates are merged over the existing ones, and journal rows are
 * appended when the same `(tweakId, appliedAt)` is not already there.
 */
class BackupManager(private val prefs: Prefs, private val journal: JournalStore) {

    /**
     * Reads a file without writing anything, for the import confirmation.
     *
     * Recognised and unknown only concern tweak ids in the journal; preferences
     * and app rates are always applied as a whole. Ignored rows are duplicates
     * or malformed entries, which the restore merges or skips by design.
     */
    fun inspect(raw: String, knownTweakIds: Set<String>): ConfigImportPreview {
        val decoded = BackupCodec.decode(raw)
        if (decoded is BackupCodec.Result.Failed) {
            return ConfigImportPreview(reason = decoded.reason)
        }
        val ok = decoded as BackupCodec.Result.Ok
        val ids = ok.backup.journal.orEmpty().map { it.tweakId }
        val seen = mutableSetOf<String>()
        val ignored = mutableListOf<String>()
        val recognized = mutableListOf<String>()
        val unknown = mutableListOf<String>()
        ids.forEach { id ->
            if (!seen.add(id)) {
                ignored += id
            } else if (id in knownTweakIds) {
                recognized += id
            } else {
                unknown += id
            }
        }
        return ConfigImportPreview(
            sourceVersion = ok.sourceVersion,
            recognized = recognized,
            unknown = unknown,
            ignored = ignored,
            skippedRows = ok.skippedJournalEntries,
        )
    }

    fun export(appVersion: String): String = BackupCodec.encode(
        Backup(
            appVersion = appVersion,
            exportedAt = journal.now(),
            preferences = currentPreferences(),
            perAppRates = prefs.perAppRates(),
            journal = journal.load(),
        ),
    )

    fun currentPreferences() = BackupPreferences(
        experimentalEnabled = prefs.experimentalEnabled,
        verifiedOnly = prefs.verifiedOnly,
        advancedMode = prefs.advancedMode,
        defaultRefreshRate = prefs.defaultRefreshRate,
        lastRefreshTargetHz = prefs.lastRefreshTargetHz,
        languageTag = prefs.languageTag,
        themeStyle = prefs.themeStyle,
        themeMode = prefs.themeMode,
        highContrast = prefs.highContrast,
        iconStyle = prefs.iconStyle,
        dismissedSuggestions = prefs.dismissedSuggestions,
        islandRecastEnabled = prefs.islandRecastEnabled,
        islandApps = prefs.islandApps(),
        islandTemplates = prefs.islandAppTemplates(),
        refreshWatcherEnabled = prefs.refreshWatcherEnabled,
    )

    fun restore(raw: String): RestoreReport {
        val decoded = BackupCodec.decode(raw)
        if (decoded is BackupCodec.Result.Failed) return RestoreReport(reason = decoded.reason)
        val ok = decoded as BackupCodec.Result.Ok
        val backup = ok.backup
        val choices = backup.preferences

        val beforeAppearance = listOf(
            prefs.themeStyle,
            prefs.themeMode,
            prefs.highContrast.toString(),
            prefs.languageTag,
            prefs.iconStyle,
        )
        var applied = 0
        fun <T> T?.restore(block: (T) -> Unit) {
            if (this == null) return
            block(this)
            applied++
        }

        choices.experimentalEnabled.restore { prefs.experimentalEnabled = it }
        choices.verifiedOnly.restore { prefs.verifiedOnly = it }
        choices.advancedMode.restore { prefs.advancedMode = it }
        choices.defaultRefreshRate.restore { prefs.defaultRefreshRate = it }
        choices.lastRefreshTargetHz.restore { prefs.lastRefreshTargetHz = it }
        choices.languageTag.restore { prefs.languageTag = it }
        choices.themeStyle.restore { prefs.themeStyle = it }
        choices.themeMode.restore { prefs.themeMode = it }
        choices.highContrast.restore { prefs.highContrast = it }
        choices.iconStyle.restore { prefs.iconStyle = it }
        choices.dismissedSuggestions.restore { prefs.dismissedSuggestions = it }
        choices.islandRecastEnabled.restore { prefs.islandRecastEnabled = it }
        choices.islandApps.restore { prefs.setIslandApps(it) }
        choices.islandTemplates.restore { prefs.setIslandTemplates(it) }
        choices.refreshWatcherEnabled.restore { prefs.refreshWatcherEnabled = it }

        val rates = backup.perAppRates
        if (rates != null) prefs.mergePerAppRates(rates)

        var added = 0
        val incoming = backup.journal
        if (incoming != null) {
            val current = journal.load()
            val seen = current.map { it.tweakId to it.appliedAt }.toMutableSet()
            val merged = current.toMutableList()
            incoming.forEach { entry ->
                if (seen.add(entry.tweakId to entry.appliedAt)) {
                    merged += entry
                    added++
                }
            }
            if (added > 0) journal.save(merged)
        }

        return RestoreReport(
            sourceVersion = ok.sourceVersion,
            preferences = applied,
            appRates = rates?.size ?: 0,
            journalRows = added,
            skippedJournalRows = ok.skippedJournalEntries,
            watcherEnabled = choices.refreshWatcherEnabled,
            restartRequired = beforeAppearance != listOf(
                prefs.themeStyle,
                prefs.themeMode,
                prefs.highContrast.toString(),
                prefs.languageTag,
                prefs.iconStyle,
            ),
        )
    }
}
