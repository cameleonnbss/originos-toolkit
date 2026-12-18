package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AboutDiagnostic
import dev.cameleonnbss.originostoolkit.core.AboutDiagnosticInput
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The compact report copied by the Diagnostic button on About. */
class AboutDiagnosticTest {

    private fun entry(index: Int, name: String = "Tweak $index") = Modification(
        id = "id-$index",
        tweakId = "tweak-$index",
        tweakName = name,
        kind = if (index % 2 == 0) ModificationKind.APPLY else ModificationKind.REVERT,
        at = "2026-12-16T10:00:%02d".format(index),
        oldValue = "0",
        newValue = "1",
    )

    private fun input(journal: List<Modification> = emptyList()) = AboutDiagnosticInput(
        versionName = "1.33.0",
        versionCode = 55,
        channel = "Bêta",
        device = "Google sdk_gphone64_x86_64",
        androidRelease = "14",
        sdk = 34,
        densityDpi = 420,
        densityScale = 2.625f,
        widthPx = 1080,
        heightPx = 2400,
        themeStyle = "origin",
        themeMode = "system (dark)",
        language = "fr",
        journal = journal,
    )

    @Test
    fun theReportNamesEveryRequestedFact() {
        val report = AboutDiagnostic.build(input())
        assertTrue(report.contains("Version: 1.33.0 (55)"))
        assertTrue(report.contains("Channel: Bêta"))
        assertTrue(
            report.contains(
                "Device: Google sdk_gphone64_x86_64 · Android 14 (SDK 34)",
            ),
        )
        assertTrue(report.contains("Density: 420 dpi (2.63x) · 1080x2400"))
        assertTrue(report.contains("Theme: origin · system (dark)"))
        assertTrue(report.contains("Language: fr"))
        assertTrue(report.contains("Journal (last 20 lines, oldest first):"))
        assertTrue(report.contains("- No entry"))
    }

    @Test
    fun theReportKeepsOnlyTheLastTwentyJournalLinesOldestFirst() {
        val journal = List(25) { index -> entry(index) }
        val report = AboutDiagnostic.build(input(journal))
        val lines = report.lines().filter { it.startsWith("- 2026-") }
        assertEquals(AboutDiagnostic.MAX_JOURNAL_LINES, lines.size)
        assertFalse("the first five entries are older than the window", report.contains("tweak-0]"))
        assertFalse(report.contains("tweak-4]"))
        assertTrue(report.contains("tweak-5]"))
        assertTrue(report.contains("tweak-24]"))
        assertTrue("oldest of the window comes first", lines.first().contains("tweak-5]"))
        assertTrue("newest comes last", lines.last().contains("tweak-24]"))
        assertTrue(lines.first().contains("REVERT"))
        assertTrue(lines[1].contains("APPLY"))
        assertTrue(lines.first().contains("0 → 1"))
    }

    @Test
    fun aMultilineTweakNameStaysOnOneLine() {
        val report = AboutDiagnostic.build(input(listOf(entry(1, "Nom\navec\r\nretours"))))
        val line = report.lines().first { it.startsWith("- 2026-") }
        assertTrue(line.contains("Nom avec retours"))
        assertFalse(line.contains("\n"))
        assertFalse(line.contains("\r"))
    }
}
