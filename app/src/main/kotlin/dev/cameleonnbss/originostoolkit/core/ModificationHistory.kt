package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import dev.cameleonnbss.originostoolkit.core.model.Action
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One line of the modification log.
 *
 * This is deliberately separate from [JournalEntry]: the journal answers "what
 * is applied now and how do I undo it", while this answers "what happened, in
 * what order, and what value did each step replace".  The two must not be
 * conflated, because applying a tweak twice is two history rows but only one
 * current journal entry.
 */
enum class ModificationKind(val id: String) {
    APPLY("apply"),
    REVERT("revert"),
    REAPPLY("reapply"),
    UNDO("undo"),
    RESTORE("restore");

    companion object {
        fun fromId(id: String?): ModificationKind =
            entries.firstOrNull { it.id == id } ?: APPLY
    }
}

data class Modification(
    val id: String,
    val tweakId: String,
    val tweakName: String,
    val kind: ModificationKind,
    /** ISO local date and time, seconds resolution. */
    val at: String,
    val oldValue: String,
    val newValue: String,
    /** Actions that undo this row; empty when the tweak declared one-shot. */
    val undoActions: List<Action> = emptyList(),
    /** Actions that put the new value back after [undoActions] ran. */
    val redoActions: List<Action> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("tweakId", tweakId)
        put("tweakName", tweakName)
        put("kind", kind.id)
        put("at", at)
        put("oldValue", oldValue)
        put("newValue", newValue)
        put("undo", actionsToJson(undoActions))
        put("redo", actionsToJson(redoActions))
    }

    companion object {
        fun fromJson(json: JSONObject): Modification = Modification(
            id = json.getString("id"),
            tweakId = json.getString("tweakId"),
            tweakName = json.optString("tweakName", json.optString("tweakId")),
            kind = ModificationKind.fromId(json.optString("kind")),
            at = json.optString("at"),
            oldValue = json.optString("oldValue"),
            newValue = json.optString("newValue"),
            undoActions = actionsFromJson(json.optJSONArray("undo")),
            redoActions = actionsFromJson(json.optJSONArray("redo")),
        )

        private fun actionsToJson(actions: List<Action>): JSONArray =
            JSONArray().also { array -> actions.forEach { array.put(it.toJson()) } }

        private fun actionsFromJson(array: JSONArray?): List<Action> {
            if (array == null) return emptyList()
            return List(array.length()) { index ->
                Action.fromJson(array.optJSONObject(index) ?: JSONObject())
            }
        }
    }
}

interface ModificationStore {
    fun load(): List<Modification>
    fun append(entry: Modification)

    fun now(): String = JournalStoreDefaults.now()

    fun newId(): String = UUID.randomUUID().toString()
}

/** Kept in one place so the journal and the history use the same clock format. */
object JournalStoreDefaults {
    fun now(): String = java.text.SimpleDateFormat(
        "yyyy-MM-dd'T'HH:mm:ss",
        java.util.Locale.US,
    ).format(java.util.Date())
}

/**
 * SharedPreferences-backed history, newest last on disk and shown newest first.
 *
 * Corrupt payloads are dropped rather than crashing. The cap keeps a phone that
 * has applied hundreds of tweaks from turning a preference into a megabyte.
 */
class SharedPrefsModificationStore(context: Context) : ModificationStore {

    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun load(): List<Modification> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val doc = JSONObject(raw)
            val entries = doc.optJSONArray("entries") ?: JSONArray()
            List(entries.length()) { index ->
                Modification.fromJson(entries.optJSONObject(index) ?: JSONObject())
            }
        }.getOrElse {
            prefs.edit().remove(KEY).apply()
            emptyList()
        }
    }

    override fun append(entry: Modification) {
        val entries = (load() + entry).takeLast(MAX_ENTRIES)
        val doc = JSONObject()
        doc.put("historyVersion", 1)
        val array = JSONArray()
        entries.forEach { array.put(it.toJson()) }
        doc.put("entries", array)
        prefs.edit().putString(KEY, doc.toString()).apply()
    }

    companion object {
        const val FILE = "modification_history"
        private const val KEY = "payload"
        const val MAX_ENTRIES = 200
    }
}
