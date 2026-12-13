package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.DiagnosticInput
import dev.cameleonnbss.originostoolkit.core.Diagnostics
import dev.cameleonnbss.originostoolkit.core.FailureRecord
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A diagnostic report is only useful if it survives the trip out of the app.
 *
 * This writes the exact text to a real file, reads it back, and checks that the
 * version, the phone, the applied tweak and the last failure all made it.
 */
class DiagnosticsFileTest {

    @Test
    fun aReportIsWrittenToDiskAndReadBackWithTheFailures() {
        val report = Diagnostics.build(
            DiagnosticInput(
                appVersion = "1.17.0",
                appVersionCode = 30,
                generatedAt = "2026-12-13 12:00 CET",
                device = DeviceSnapshot(
                    model = "V2547A",
                    brand = "vivo",
                    manufacturer = "vivo",
                    androidRelease = "15",
                    sdk = 35,
                ),
                shizuku = ShizukuState(),
                writeSettings = true,
                failures = listOf(
                    FailureRecord(
                        at = "2026-12-13 11:55:00",
                        tweakId = "density-compact",
                        message = "wm density 414 -> error: no permission",
                    ),
                ),
            ),
        )

        val file = File.createTempFile("originos-diagnostics-", ".txt")
        try {
            file.writeText(report)
            val readBack = file.readText()

            assertTrue(file.length() > 500)
            assertTrue(readBack.startsWith("## OriginOS Toolkit diagnostics"))
            assertTrue(readBack.contains("1.17.0 (30)"))
            assertTrue(readBack.contains("Phone: V2547A · vivo"))
            assertTrue(readBack.contains("### Recent failures"))
            assertTrue(readBack.contains("density-compact"))
            assertTrue(readBack.contains("no permission"))
            assertFalse(readBack.contains("SECRET-BUILD-123"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun aHealthyReportSaysThereWasNoFailure() {
        val report = Diagnostics.build(DiagnosticInput(appVersion = "1.17.0", appVersionCode = 30))
        assertTrue(report.contains("- No failure recorded"))
    }
}
