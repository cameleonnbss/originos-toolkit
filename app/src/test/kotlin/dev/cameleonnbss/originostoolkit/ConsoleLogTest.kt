package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.ConsoleLog
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.formatDuration
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * The console's honesty lives in this model: a failure must keep its real error
 * text, and the history must survive a restart without growing forever.
 */
class ConsoleLogTest {

    @Test
    fun aSuccessfulRunRoundTrips() {
        val run = ConsoleRun(
            command = "getprop ro.build.version.release",
            stdout = "15",
            stderr = "",
            exitCode = 0,
            durationMs = 42,
            atMillis = 1_700_000_000_000,
        )

        val decoded = ConsoleLog.decode(ConsoleLog.encode(listOf(run))).single()

        assertEquals(run, decoded)
        assertTrue(decoded.ok)
        assertEquals("15", decoded.visibleOutput)
        assertEquals("", decoded.errorText)
    }

    @Test
    fun aFailureKeepsBothStreamsAndTheRealError() {
        val run = ConsoleRun(
            command = "pm list packages -3",
            stdout = "package:com.example.partial",
            stderr = "java.lang.SecurityException: shell permission denied",
            exitCode = 1,
            durationMs = 1_250,
            atMillis = 1_700_000_000_001,
        )

        val decoded = ConsoleLog.decode(ConsoleLog.encode(listOf(run))).single()

        assertEquals(run, decoded)
        assertNotEquals(0, decoded.exitCode)
        assertEquals("java.lang.SecurityException: shell permission denied", decoded.errorText)
        assertTrue(decoded.visibleOutput.contains("package:com.example.partial"))
        assertTrue(decoded.visibleOutput.contains("SecurityException"))
    }

    @Test
    fun aBlankFailureStillHasARealErrorFallback() {
        val run = ConsoleRun(command = "cmd power set-fixed-performance-mode-enabled true", exitCode = 126)

        assertEquals("exited with code 126", run.errorText)
        assertEquals("", run.visibleOutput)
        assertTrue(run.errorText.isNotBlank())
    }

    @Test
    fun onlyTheLastFortyRunsAreKept() {
        val runs = (0 until 50).map { index ->
            ConsoleRun(command = "cmd-$index", exitCode = 0, durationMs = index.toLong())
        }

        val decoded = ConsoleLog.decode(ConsoleLog.encode(runs))

        assertEquals(ConsoleLog.MAX_ENTRIES, decoded.size)
        assertEquals("cmd-10", decoded.first().command)
        assertEquals("cmd-49", decoded.last().command)
    }

    @Test
    fun corruptOrPartialHistoryDoesNotCrash() {
        assertEquals(emptyList<ConsoleRun>(), ConsoleLog.decode(null))
        assertEquals(emptyList<ConsoleRun>(), ConsoleLog.decode(""))
        assertEquals(emptyList<ConsoleRun>(), ConsoleLog.decode("not json"))
        assertEquals(emptyList<ConsoleRun>(), ConsoleLog.decode("{}"))

        val mixed = JSONArray().apply {
            put(JSONObject().put("stdout", "no command")) // skipped row
            put("a string, not a row") // skipped row
            put(
                JSONObject()
                    .put("command", "wm size")
                    .put("stdout", "Physical size: 1080x2400")
                    .put("futureField", "ignored"),
            )
        }
        val decoded = ConsoleLog.decode(mixed.toString())

        assertEquals(1, decoded.size)
        assertEquals("wm size", decoded.single().command)
        assertEquals(0, decoded.single().exitCode)
        assertEquals("Physical size: 1080x2400", decoded.single().stdout)
    }

    @Test
    fun durationIsReadableAtEveryBoundary() {
        assertEquals("0 ms", formatDuration(0, Locale.US))
        assertEquals("0 ms", formatDuration(-25, Locale.US))
        assertEquals("999 ms", formatDuration(999, Locale.US))
        assertEquals("1.2 s", formatDuration(1_200, Locale.US))
        assertEquals("59.9 s", formatDuration(59_900, Locale.US))
        assertEquals("1 min 05 s", formatDuration(65_000, Locale.US))
        assertEquals("2 min 00 s", formatDuration(120_000, Locale.US))
    }
}
