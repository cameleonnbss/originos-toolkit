package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.Backup
import dev.cameleonnbss.originostoolkit.core.BackupCodec
import dev.cameleonnbss.originostoolkit.core.BackupPreferences
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.model.Action
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the backup file rules.
 *
 * The format is the contract between two installations of the app, so it is
 * tested without Android: a reader that throws or half-applies a file is how a
 * restore destroys choices instead of saving them.
 */
class BackupCodecTest {

    private fun entry(id: String = "pin-peak-rate") = JournalEntry(
        tweakId = id,
        name = "Pin the peak refresh rate",
        appliedAt = "2026-12-11T10:00:00",
        inverse = listOf(
            Action(
                "settings_put",
                mapOf("ns" to "system", "key" to "peak_refresh_rate", "value" to "60.0"),
            ),
        ),
        note = "captured before the write",
    )

    private fun fullBackup() = Backup(
        appVersion = "1.9.0",
        exportedAt = "2026-12-11T10:00:00",
        preferences = BackupPreferences(
            experimentalEnabled = true,
            verifiedOnly = true,
            advancedMode = false,
            defaultRefreshRate = 120,
            lastRefreshTargetHz = 90,
            languageTag = "fr",
            themeStyle = "glass",
            themeMode = "dark",
            highContrast = true,
            iconStyle = "prism",
            dismissedSuggestions = setOf("pin-max", "overlay"),
            islandRecastEnabled = true,
            islandApps = listOf("com.android.chrome", "com.tencent.mm"),
            islandTemplates = mapOf("com.android.chrome" to 2),
            refreshWatcherEnabled = true,
        ),
        perAppRates = mapOf("com.miHoYo.genshin" to 120, "com.google.android.apps.youtube.music" to 90),
        journal = listOf(entry(), entry("animations-off")),
    )

    private fun decodeOk(raw: String): BackupCodec.Result.Ok {
        val result = BackupCodec.decode(raw)
        assertTrue("expected a successful decode, got $result", result is BackupCodec.Result.Ok)
        return result as BackupCodec.Result.Ok
    }

    @Test
    fun `the file names its format and version`() {
        val json = JSONObject(BackupCodec.encode(fullBackup()))
        assertEquals(BackupCodec.FORMAT, json.getString("format"))
        assertEquals(BackupCodec.CURRENT_VERSION, json.getInt("version"))
    }

    @Test
    fun `a round trip keeps every section`() {
        val original = fullBackup()
        val decoded = decodeOk(BackupCodec.encode(original)).backup

        assertEquals(original.preferences, decoded.preferences)
        assertEquals(original.perAppRates, decoded.perAppRates)
        assertEquals(original.journal, decoded.journal)
        assertEquals(original.appVersion, decoded.appVersion)
        assertEquals(original.exportedAt, decoded.exportedAt)
    }

    @Test
    fun `a journal inverse survives with its values`() {
        val restored = decodeOk(BackupCodec.encode(fullBackup())).backup.journal.orEmpty().first()
        assertEquals("pin-peak-rate", restored.tweakId)
        assertEquals(1, restored.inverse.size)
        assertEquals("settings_put", restored.inverse.first().op)
        assertEquals("system", restored.inverse.first().namespace)
        assertEquals("peak_refresh_rate", restored.inverse.first().settingKey)
        assertEquals("60.0", restored.inverse.first().settingValue)
    }

    @Test
    fun `a file without a version reads as version zero`() {
        val raw = """
            {"format":"${BackupCodec.FORMAT}","perAppRates":{"com.example.app":90}}
        """.trimIndent()

        val result = decodeOk(raw)
        assertEquals(0, result.sourceVersion)
        assertEquals(mapOf("com.example.app" to 90), result.backup.perAppRates)
        assertEquals(BackupPreferences(), result.backup.preferences)
        assertNull(result.backup.journal)
    }

    @Test
    fun `a newer format is refused whole`() {
        val raw = """
            {"format":"${BackupCodec.FORMAT}","version":${BackupCodec.CURRENT_VERSION + 1},
             "preferences":{"experimentalEnabled":true}}
        """.trimIndent()

        val result = BackupCodec.decode(raw)
        assertEquals(
            BackupCodec.Result.Failed(BackupCodec.Reason.TOO_NEW),
            result,
        )
    }

    @Test
    fun `a foreign json file is refused`() {
        val result = BackupCodec.decode("""{"name":"not a backup","entries":[1,2,3]}""")
        assertEquals(BackupCodec.Result.Failed(BackupCodec.Reason.NOT_A_BACKUP), result)
    }

    @Test
    fun `a file that is not json is refused`() {
        val result = BackupCodec.decode("this is not json at all")
        assertEquals(BackupCodec.Result.Failed(BackupCodec.Reason.NOT_JSON), result)
    }

    @Test
    fun `unknown keys and wrong types are ignored`() {
        val raw = """
            {"format":"${BackupCodec.FORMAT}","version":1,
             "futureSection":{"whatever":true},
             "preferences":{
               "experimentalEnabled":"true",
               "verifiedOnly":42,
               "themeStyle":"glass",
               "somethingFromLater":[1,2,3]
             }}
        """.trimIndent()

        val preferences = decodeOk(raw).backup.preferences
        // A boolean sent as a string is still readable; a number where a boolean
        // belongs is not, and reads as absent.
        assertEquals(true, preferences.experimentalEnabled)
        assertNull(preferences.verifiedOnly)
        assertEquals("glass", preferences.themeStyle)
        assertNull(preferences.advancedMode)
    }

    @Test
    fun `a broken journal row is skipped, not the whole file`() {
        val raw = """
            {"format":"${BackupCodec.FORMAT}","version":1,
             "journal":[
               {"name":"no id here"},
               {"tweakId":"good-one","name":"Good","appliedAt":"2026-01-01T00:00:00",
                "inverse":[{"op":"svc","service":"animator","value":"0"}]}
             ]}
        """.trimIndent()

        val result = decodeOk(raw)
        assertEquals(1, result.skippedJournalEntries)
        assertEquals(listOf("good-one"), result.backup.journal?.map { it.tweakId })
    }

    @Test
    fun `rates outside a sane range are dropped`() {
        val raw = """
            {"format":"${BackupCodec.FORMAT}","version":1,
             "perAppRates":{"com.good":120,"com.zero":0,"com.mad":100000,"com.text":"90"}}
        """.trimIndent()

        assertEquals(mapOf("com.good" to 120), decodeOk(raw).backup.perAppRates)
    }

    @Test
    fun `a file with only rates leaves the settings absent`() {
        // This is what restoring an old file must look like: the sections it does
        // not mention stay null, so the applier cannot blank them.
        val raw = """{"format":"${BackupCodec.FORMAT}","perAppRates":{"com.example.app":60}}"""
        val backup = decodeOk(raw).backup

        assertNull(backup.preferences.experimentalEnabled)
        assertNull(backup.preferences.themeStyle)
        assertNull(backup.preferences.highContrast)
        assertNull(backup.preferences.languageTag)
        assertNull(backup.preferences.islandApps)
        assertNull(backup.preferences.refreshWatcherEnabled)
        assertNull(backup.journal)
    }

    @Test
    fun `an empty preferences block decodes to absent values`() {
        val raw = """{"format":"${BackupCodec.FORMAT}","version":1,"preferences":{}}"""
        val backup = decodeOk(raw).backup
        assertEquals(BackupPreferences(), backup.preferences)
    }

    @Test
    fun `blank strings are treated as absent`() {
        val raw = """{"format":"${BackupCodec.FORMAT}","version":1,"preferences":{"themeStyle":"","languageTag":" "}}"""
        val preferences = decodeOk(raw).backup.preferences
        assertNull(preferences.themeStyle)
        assertNull(preferences.languageTag)
    }
}
