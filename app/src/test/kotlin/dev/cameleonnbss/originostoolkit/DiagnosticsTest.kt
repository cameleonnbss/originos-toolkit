package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.BackupPreferences
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.DiagnosticInput
import dev.cameleonnbss.originostoolkit.core.Diagnostics
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins what the diagnostic report says, and what it never says.
 *
 * This text is made to leave the phone and land in a public issue, so the
 * redaction rules are part of the feature, not a nicety: a test that only reads
 * the happy path would let the next field quietly add a device identifier.
 */
class DiagnosticsTest {

    private fun action(value: String = "60.0") = Action(
        "settings_put",
        mapOf("ns" to "system", "key" to "peak_refresh_rate", "value" to value),
    )

    private fun entry(
        id: String = "force-max-refresh-rate",
        name: String = "Force the maximum refresh rate",
        inverse: List<Action> = listOf(action()),
        note: String = "private note that must not be copied",
    ) = JournalEntry(
        tweakId = id,
        name = name,
        appliedAt = "2026-12-11T10:00:00",
        inverse = inverse,
        note = note,
    )

    private fun healthy() = DiagnosticInput(
        appVersion = "1.10.0",
        appVersionCode = 22,
        generatedAt = "2026-12-11 23:00 CET",
        device = DeviceSnapshot(
            model = "V2547A",
            brand = "vivo",
            manufacturer = "vivo",
            fingerprint = "vivo/V2547A/SECRET-BUILD-123",
            androidRelease = "15",
            sdk = 35,
            originOsVersion = "6.0",
            density = 420,
            resolution = "1260x2800",
        ),
        currentHz = 120f,
        supportedHz = listOf(60f, 90f, 120f),
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        runner = "Shizuku (shell uid 2000)",
        level = AccessLevel.SHELL,
        writeSettings = true,
        usageAccess = true,
        overlayAccess = true,
        notificationAccess = true,
        preferences = BackupPreferences(
            experimentalEnabled = false,
            verifiedOnly = true,
            advancedMode = true,
            defaultRefreshRate = 120,
            lastRefreshTargetHz = 90,
            languageTag = "fr",
            themeStyle = "origin",
            themeMode = "dark",
            iconStyle = "gauge",
            dismissedSuggestions = setOf("pin-max"),
            islandRecastEnabled = true,
            islandApps = listOf("com.android.chrome"),
            islandTemplates = mapOf("com.android.chrome" to 2),
            refreshWatcherEnabled = true,
        ),
        overlayEnabled = true,
        frameLockHz = 0,
        perAppRates = mapOf(
            "com.example.video" to 60,
            "com.example.game" to 120,
        ),
        journal = listOf(entry()),
    )

    @Test
    fun fullReportListsThePhoneTheAccessTheSettingsAndTheJournal() {
        val report = Diagnostics.build(healthy())

        assertTrue(report.contains("### Device"))
        assertTrue(report.contains("Android: 15 (SDK 35)"))
        assertTrue(report.contains("Phone: V2547A · vivo"))
        assertTrue(report.contains("OriginOS: 6.0"))
        assertTrue(report.contains("120 Hz now"))
        assertTrue(report.contains("modes 60 Hz / 90 Hz / 120 Hz"))

        assertTrue(report.contains("Shizuku: running, permission granted"))
        assertTrue(report.contains("Modify system settings: granted"))
        assertTrue(report.contains("Notification access: granted"))

        assertTrue(report.contains("Default refresh rate: 120 Hz"))
        assertTrue(report.contains("Frame lock: not pinned"))
        assertTrue(report.contains("Refresh watcher: on"))
        assertTrue(report.contains("  - com.example.game: 120 Hz"))
        assertTrue(report.contains("Language: fr"))

        assertTrue(report.contains("Entries: 1, oldest first"))
        assertTrue(report.contains("settings put system peak_refresh_rate 60.0"))
    }

    @Test
    fun healthyReportCarriesNoWarningWords() {
        val report = Diagnostics.build(healthy())

        assertFalse(report.contains("not granted"))
        assertFalse(report.contains("not readable"))
        assertFalse(report.contains("error:"))
        assertFalse(report.contains("unknown"))
        assertFalse(report.contains("none"))
    }

    @Test
    fun emptyJournalAndNoRatesStayReadable() {
        val report = Diagnostics.build(
            DiagnosticInput(
                appVersion = "1.10.0",
                appVersionCode = 22,
                device = DeviceSnapshot(model = "V2547A", brand = "vivo", androidRelease = "15", sdk = 35),
            ),
        )

        assertTrue(report.contains("Per-app rates: none"))
        assertTrue(report.contains("Entries: none · nothing was applied from this app"))
        assertTrue(report.contains("Modify system settings: not granted"))
    }

    @Test
    fun missingGrantsAndTheShizukuStatesAreNamed() {
        val denied = Diagnostics.build(
            healthy().copy(
                shizuku = ShizukuState(binderAlive = true, permissionGranted = false),
                writeSettings = false,
                usageAccess = false,
            ),
        )
        assertTrue(denied.contains("Shizuku: running, permission not granted"))
        assertTrue(denied.contains("Usage access: not granted"))

        val stopped = Diagnostics.build(healthy().copy(shizuku = ShizukuState()))
        assertTrue(stopped.contains("Shizuku: not running"))
    }

    @Test
    fun originOsIsReportedWithoutAGuess() {
        val unreadable = Diagnostics.build(
            healthy().copy(
                device = DeviceSnapshot(model = "V2547A", brand = "vivo", manufacturer = "vivo"),
            ),
        )
        assertTrue(unreadable.contains("OriginOS: version not readable from this app"))

        val other = Diagnostics.build(
            healthy().copy(
                device = DeviceSnapshot(
                    model = "Pixel 9",
                    brand = "google",
                    manufacturer = "Google",
                    androidRelease = "15",
                    sdk = 35,
                ),
            ),
        )
        assertTrue(other.contains("OriginOS: not a Vivo/iQOO build"))
    }

    @Test
    fun journalNotesAreNeverCopied() {
        val report = Diagnostics.build(healthy())

        assertFalse(report.contains("private note"))
        assertTrue(report.contains("force-max-refresh-rate"))
    }

    @Test
    fun theBuildFingerprintIsNeverPrinted() {
        val report = Diagnostics.build(healthy())

        assertFalse(report.contains("SECRET-BUILD-123"))
        assertFalse(report.contains("fingerprint", ignoreCase = true))
    }

    @Test
    fun anExternalValueCannotForgeANewLineOrSection() {
        val report = Diagnostics.build(
            healthy().copy(
                device = DeviceSnapshot(
                    model = "V2547A\n- Serial: 0000",
                    brand = "vivo",
                    androidRelease = "15",
                    sdk = 35,
                ),
                journal = listOf(
                    entry(
                        name = "Pin the rate\n## Fake section\n- Serial: 0000",
                        note = "anything",
                    ),
                ),
            ),
        )

        assertTrue(report.contains("V2547A - Serial: 0000"))
        assertTrue(report.lines().none { it.startsWith("- Serial:") })
        assertTrue(report.lines().none { it.startsWith("## Fake") })
    }

    @Test
    fun theJournalIsCappedToItsLastRows() {
        val entries = (0 until 30).map { index ->
            entry(id = "id-%02d".format(index), name = "Tweak $index")
        }
        val report = Diagnostics.build(healthy().copy(journal = entries))

        assertTrue(report.contains("Entries: 30, showing the last 25, oldest first"))
        assertTrue(report.contains("id-29"))
        assertFalse(report.contains("id-04"))
        assertTrue(report.contains("id-05"))
    }

    @Test
    fun inverseStepsAreCappedAndCounted() {
        val steps = (0 until 10).map { index -> action("$index") }
        val report = Diagnostics.build(
            healthy().copy(journal = listOf(entry(inverse = steps))),
        )

        assertTrue(report.contains("10 undo step(s)"))
        assertTrue(report.contains("(+6 more)"))
        assertTrue(report.contains("settings put system peak_refresh_rate 3"))
        assertFalse(report.contains("settings put system peak_refresh_rate 4"))
    }

    @Test
    fun wholeRatesStayWhole() {
        val report = Diagnostics.build(
            healthy().copy(currentHz = 59.94f, supportedHz = listOf(60f, 119.88f)),
        )

        assertTrue(report.contains("59.9 Hz now"))
        assertTrue(report.contains("119.9 Hz"))
    }
}
