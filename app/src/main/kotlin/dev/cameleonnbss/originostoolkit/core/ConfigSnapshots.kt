package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/** One safety point: the tweaks that were applied at a given moment. */
data class ConfigSnapshot(
    val id: String,
    val at: String,
    val label: String,
    val entries: List<Entry>,
) {
    data class Entry(val tweakId: String, val name: String)
}

/** The ten-point safety net, newest first. */
interface SnapshotStore {
    fun load(): List<ConfigSnapshot>
    fun record(label: String, journal: List<JournalEntry>)
}

/**
 * A small on-disk ring of the last ten configurations.
 *
 * Only the applied tweak ids and their names are stored. Restoring means
 * "revert what is applied now, then apply these catalog tweaks again"; the
 * catalog is the source of the commands, so a snapshot survives a rename and
 * cannot carry a stale private command.
 */
class SharedPrefsSnapshotStore(context: Context) : SnapshotStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun load(): List<ConfigSnapshot> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val doc = JSONObject(raw)
            val array = doc.optJSONArray("snapshots") ?: JSONArray()
            List(array.length()) { index ->
                val json = array.optJSONObject(index) ?: JSONObject()
                val entries = json.optJSONArray("entries") ?: JSONArray()
                ConfigSnapshot(
                    id = json.getString("id"),
                    at = json.optString("at"),
                    label = json.optString("label"),
                    entries = List(entries.length()) { i ->
                        val entry = entries.optJSONObject(i) ?: JSONObject()
                        ConfigSnapshot.Entry(
                            tweakId = entry.optString("tweakId"),
                            name = entry.optString("name"),
                        )
                    }.filter { it.tweakId.isNotBlank() },
                )
            }
        }.getOrElse {
            prefs.edit().remove(KEY).apply()
            emptyList()
        }
    }

    override fun record(label: String, journal: List<JournalEntry>) {
        val entry = ConfigSnapshot(
            id = UUID.randomUUID().toString(),
            at = now(),
            label = label,
            entries = journal.map { ConfigSnapshot.Entry(it.tweakId, it.name) },
        )
        val next = (listOf(entry) + load()).take(MAX)
        val array = JSONArray()
        next.forEach { snapshot ->
            val json = JSONObject()
                .put("id", snapshot.id)
                .put("at", snapshot.at)
                .put("label", snapshot.label)
            val entries = JSONArray()
            snapshot.entries.forEach {
                entries.put(JSONObject().put("tweakId", it.tweakId).put("name", it.name))
            }
            json.put("entries", entries)
            array.put(json)
        }
        prefs.edit().putString(KEY, JSONObject().put("snapshots", array).toString()).apply()
    }

    private fun now(): String = JournalStoreDefaults.now()

    companion object {
        const val FILE = "config_snapshots"
        private const val KEY = "payload"
        const val MAX = 10
    }
}
