package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.content.Intent
import dev.cameleonnbss.originostoolkit.core.Backup
import dev.cameleonnbss.originostoolkit.core.BackupCodec
import dev.cameleonnbss.originostoolkit.core.BackupPreferences
import dev.cameleonnbss.originostoolkit.core.ConfigImport
import dev.cameleonnbss.originostoolkit.core.ConfigShare
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.BackupManager
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.Prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The export must leave through a content URI, and the import must read that
 * same URI back as a real file — not as a `file://` path.
 */
@RunWith(RobolectricTestRunner::class)
class ConfigTransferTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    /**
     * FileProvider keeps a static authority -> root map. Robolectric gives every
     * test method a fresh data directory, so without this the second test would
     * compare a new cache path against the first test's root.
     */
    @Before
    @After
    fun resetFileProvider() {
        runCatching {
            val field = androidx.core.content.FileProvider::class.java
                .getDeclaredField("sCache")
                .apply { isAccessible = true }
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }
    }

    private fun entry(id: String) = JournalEntry(
        tweakId = id,
        name = id,
        appliedAt = "2026-12-13T20:00:00",
        inverse = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "show_touches", "value" to "0")),
        ),
    )

    private val json = BackupCodec.encode(
        Backup(
            appVersion = "1.26.0",
            exportedAt = "2026-12-13T20:00:00",
            preferences = BackupPreferences(themeStyle = "glass", themeMode = "dark"),
            perAppRates = mapOf("com.example.player" to 120),
            journal = listOf(entry("show-touches"), entry("unknown-future-tweak"), entry("show-touches")),
        ),
    )

    @Test
    fun `the share intent exposes a readable content URI and the JSON survives`() {
        val intent = ConfigShare.shareIntent(context, json)
        val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
        assertNotNull(uri)
        assertEquals("content", uri!!.scheme)
        assertEquals("${context.packageName}.files", uri.authority)
        assertFalse(uri.toString().contains("file://"))
        assertEquals(ConfigShare.MIME_TYPE, intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)

        val readBack = context.contentResolver.openInputStream(uri)!!.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        }
        val decoded = BackupCodec.decode(readBack)
        assertTrue(decoded is BackupCodec.Result.Ok)
        val backup = (decoded as BackupCodec.Result.Ok).backup
        assertEquals("1.26.0", backup.appVersion)
        assertEquals("glass", backup.preferences.themeStyle)
        assertEquals(120, backup.perAppRates?.get("com.example.player"))
        assertEquals(3, backup.journal?.size)
    }

    @Test
    fun `an ACTION_VIEW intent is parsed and classified`() {
        val uri = ConfigShare.writeSharedFile(context, json)
        // `setType` clears the data URI by design; a real VIEW intent carries both.
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/json")
        }

        val raw = ConfigImport.read(context, intent)
        assertEquals(json, raw)

        val manager = BackupManager(Prefs(context), object : JournalStore {
            override fun load() = emptyList<JournalEntry>()
            override fun save(entries: List<JournalEntry>) = Unit
        })
        val preview = manager.inspect(
            raw = raw!!,
            knownTweakIds = setOf("show-touches", "clock-24-hour"),
        )
        assertTrue(preview.ok)
        assertEquals(listOf("show-touches"), preview.recognized)
        assertEquals(listOf("unknown-future-tweak"), preview.unknown)
        assertEquals(listOf("show-touches"), preview.ignored)
    }

    @Test
    fun `a non VIEW intent is ignored`() {
        val uri = ConfigShare.writeSharedFile(context, json)
        val intent = Intent(Intent.ACTION_SEND).apply {
            setDataAndType(uri, "application/json")
        }
        assertEquals(null, ConfigImport.read(context, intent))
    }
}
