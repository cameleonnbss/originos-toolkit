package dev.cameleonnbss.originostoolkit

import android.app.Application
import android.content.Context
import dev.cameleonnbss.originostoolkit.core.BackupCodec
import dev.cameleonnbss.originostoolkit.core.BackupManager
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.SharedPrefsFailureStore
import dev.cameleonnbss.originostoolkit.core.SharedPrefsJournalStore
import dev.cameleonnbss.originostoolkit.core.SharedPrefsModificationStore
import dev.cameleonnbss.originostoolkit.core.SharedPrefsSnapshotStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** A bare application so the fixture files are on disk before any preference is read. */
class MigrationTestApplication : Application()

/**
 * Replays the 1.30.4 → 1.30.5 upgrade on the real persisted formats.
 *
 * The XML files under `migration/v1304/shared_prefs/` are the SharedPreferences
 * files the 1.30.4 release wrote to `/data/data/<package>/shared_prefs/`: the
 * four stores have the same schema in 1.30.4 and 1.30.5. The test copies them
 * into the application data directory before the first read, then opens the
 * ordinary stores and checks every value, including the unknown legacy key and
 * the export built from them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = MigrationTestApplication::class, sdk = [34])
class Migration1305Test {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun installV1304Data() {
        val directory = File(context.dataDir, "shared_prefs").apply { mkdirs() }
        listOf("settings", "journal", "config_snapshots", "modification_history", "failures")
            .forEach { name ->
                val resource = "migration/v1304/shared_prefs/$name.xml"
                val bytes = requireNotNull(javaClass.classLoader?.getResourceAsStream(resource)) {
                    "missing fixture $resource"
                }.use { it.readBytes() }
                File(directory, "$name.xml").writeBytes(bytes)
            }
    }

    @Test
    fun everyPreferenceFrom1304IsStillReadAfterUpgrade() {
        installV1304Data()

        val prefs = Prefs(context)

        assertTrue(prefs.experimentalEnabled)
        assertTrue(prefs.verifiedOnly)
        assertTrue(prefs.advancedMode)
        assertTrue(prefs.overlayEnabled)
        assertTrue(prefs.firstStepsAutoShown)
        assertTrue(prefs.firstStepsCompleted)
        assertTrue(prefs.refreshWatcherEnabled)
        assertEquals(144, prefs.defaultRefreshRate)
        assertEquals(120, prefs.lastRefreshTargetHz)
        assertEquals(mapOf("com.example.game" to 144, "com.android.settings" to 60), prefs.perAppRates())
        assertEquals("120.0", prefs.watcherOriginalPeak)
        assertEquals("60.0", prefs.watcherOriginalMin)
        assertEquals("fr", prefs.languageTag)
        assertEquals("dumpsys SurfaceFlinger --latency", prefs.consoleHistory.single().command)
        assertEquals(42L, prefs.consoleHistory.single().durationMs)
        assertEquals("expressive", prefs.themeStyle)
        assertEquals("dark", prefs.themeMode)
        assertTrue(prefs.darkScheduleEnabled)
        assertEquals(1320, prefs.darkScheduleStart)
        assertEquals(420, prefs.darkScheduleEnd)
        assertEquals("glass", prefs.iconStyle)
        assertEquals(60, prefs.frameLockHz)
        assertEquals(setOf("pin-refresh-120"), prefs.dismissedSuggestions)
        assertEquals(setOf("show-touches", "clock-24-hour"), prefs.favoriteTweaks)
        assertTrue(prefs.islandRecastEnabled)
        assertEquals(listOf("com.tencent.mm", "com.android.settings"), prefs.islandApps())
        assertEquals(mapOf("com.tencent.mm" to 2, "com.android.settings" to 1), prefs.islandAppTemplates())
        assertEquals(listOf("appuis", "frequence"), prefs.recentSearches())
        assertEquals(
            "keep-me",
            context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getString("legacy_unknown_key", null),
        )
    }

    @Test
    fun journalSnapshotsHistoryAndFailuresSurviveTheUpgrade() {
        installV1304Data()

        val journal = SharedPrefsJournalStore(context).load()
        assertEquals(2, journal.size)
        assertEquals("show-touches", journal[0].tweakId)
        assertEquals("Afficher les appuis tactiles", journal[0].name)
        assertEquals("2026-12-15T18:42:10", journal[0].appliedAt)
        assertEquals("essai", journal[0].note)
        assertEquals(1, journal[0].inverse.size)
        assertEquals("settings_put", journal[0].inverse[0].op)
        assertEquals("system", journal[0].inverse[0].namespace)
        assertEquals("show_touches", journal[0].inverse[0].settingKey)
        assertEquals("0", journal[0].inverse[0].settingValue)
        assertEquals("clock-24-hour", journal[1].tweakId)
        assertEquals("12", journal[1].inverse.single().settingValue)

        val snapshots = SharedPrefsSnapshotStore(context).load()
        assertEquals(1, snapshots.size)
        assertEquals("11111111-1111-4111-8111-111111111111", snapshots.single().id)
        assertEquals("Avant Show touches", snapshots.single().label)
        assertEquals("clock-24-hour", snapshots.single().entries.single().tweakId)

        val history = SharedPrefsModificationStore(context).load()
        assertEquals(2, history.size)
        assertEquals("apply", history[0].kind.id)
        assertEquals("undo", history[1].kind.id)
        assertEquals("0", history[0].oldValue)
        assertEquals("1", history[0].newValue)
        assertEquals("show_touches", history[0].undoActions.single().settingKey)
        assertEquals("1", history[0].redoActions.single().settingValue)

        val failures = SharedPrefsFailureStore(context).load()
        assertEquals(1, failures.size)
        assertEquals("refresh-rate-lock", failures.single().tweakId)
        assertEquals("Settings write refused", failures.single().message)
    }

    @Test
    fun theUpgradeKeepsEverythingElseWhenTheUserChangesOneSetting() {
        installV1304Data()
        val before = Prefs(context)

        // A normal 1.30.5 action: switch the look. It must not reset the rest.
        before.themeStyle = "glass"

        val after = Prefs(context)
        assertEquals("glass", after.themeStyle)
        assertEquals("dark", after.themeMode)
        assertEquals("fr", after.languageTag)
        assertEquals(setOf("show-touches", "clock-24-hour"), after.favoriteTweaks)
        assertEquals(144, after.perAppRates()["com.example.game"])
        assertEquals("keep-me", context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("legacy_unknown_key", null))
        assertEquals(2, SharedPrefsJournalStore(context).load().size)
        assertEquals(1, SharedPrefsSnapshotStore(context).load().size)
        assertEquals(2, SharedPrefsModificationStore(context).load().size)
    }

    @Test
    fun theExportAfterUpgradeCarriesThe1304ChoicesAndJournal() {
        installV1304Data()

        val raw = BackupManager(Prefs(context), SharedPrefsJournalStore(context)).export("1.30.5")
        val decoded = BackupCodec.decode(raw)
        assertTrue("export must decode: $decoded", decoded is BackupCodec.Result.Ok)
        val backup = (decoded as BackupCodec.Result.Ok).backup
        assertEquals("expressive", backup.preferences.themeStyle)
        assertEquals("dark", backup.preferences.themeMode)
        assertEquals("fr", backup.preferences.languageTag)
        assertEquals(144, backup.preferences.defaultRefreshRate)
        assertEquals(mapOf("com.example.game" to 144, "com.android.settings" to 60), backup.perAppRates)
        assertEquals(2, backup.journal.orEmpty().size)
        assertEquals("show-touches", backup.journal.orEmpty().first().tweakId)
    }
}
