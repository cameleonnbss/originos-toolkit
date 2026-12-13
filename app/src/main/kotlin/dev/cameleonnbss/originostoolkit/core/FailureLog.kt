package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The last few things that failed, kept for the diagnostic report.
 *
 * This is deliberately separate from the journal: a journal entry means "this
 * change is applied and can be undone". A failure means "this command did not
 * do what the user asked". Mixing them would make the journal offer an undo for
 * a tweak that never landed.
 */
data class FailureRecord(
    val at: String,
    val tweakId: String,
    val message: String,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("at", at)
        .put("tweakId", tweakId)
        .put("message", message)

    companion object {
        fun fromJson(json: JSONObject) = FailureRecord(
            at = json.optString("at"),
            tweakId = json.optString("tweakId"),
            message = json.optString("message"),
        )
    }
}

interface FailureStore {
    fun load(): List<FailureRecord>
    fun record(tweakId: String, message: String)
}

/**
 * Small, capped, SharedPreferences-backed failure list.
 *
 * A corrupt payload is dropped. This log is useful evidence, not state the app
 * needs to start, so it must never be a reason for a crash.
 */
class SharedPrefsFailureStore(context: Context) : FailureStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun load(): List<FailureRecord> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONObject(raw).optJSONArray("entries") ?: JSONArray()
            List(array.length()) { index ->
                FailureRecord.fromJson(array.optJSONObject(index) ?: JSONObject())
            }
        }.getOrElse {
            prefs.edit().remove(KEY).apply()
            emptyList()
        }
    }

    override fun record(tweakId: String, message: String) {
        val clean = message.lineSequence().firstOrNull { it.isNotBlank() }
            ?.trim()
            ?.take(MAX_MESSAGE)
            .orEmpty()
        if (clean.isEmpty()) return
        val next = (load() + FailureRecord(
            at = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
            tweakId = tweakId,
            message = clean,
        )).takeLast(MAX_ENTRIES)
        val array = JSONArray()
        next.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY, JSONObject().put("entries", array).toString()).apply()
    }

    private companion object {
        const val FILE = "failures"
        const val KEY = "payload"
        const val MAX_ENTRIES = 10
        const val MAX_MESSAGE = 240
    }
}
