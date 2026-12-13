package dev.cameleonnbss.originostoolkit.core

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * One command run from the in-app console, with everything the screen needs to
 * stay honest about what happened.
 *
 * The old entry kept one `output` string and an `ok` flag. That dropped stderr
 * whenever stdout also had text — which is exactly the case where a command
 * half-worked and its real error is the interesting part — and it could not say
 * how long the command took or which exit code came back.
 */
data class ConsoleRun(
    val command: String,
    val stdout: String = "",
    val stderr: String = "",
    val exitCode: Int = 0,
    val durationMs: Long = 0L,
    val atMillis: Long = 0L,
) {
    val ok: Boolean get() = exitCode == 0

    /**
     * The real error, never a blank box.
     *
     * A shell can fail without printing anything (a killed process, a refused
     * permission with no message), so the exit code is the last honest fallback.
     */
    val errorText: String
        get() = when {
            ok -> ""
            stderr.isNotBlank() -> stderr.trim()
            stdout.isNotBlank() -> stdout.trim()
            else -> "exited with code $exitCode"
        }

    /** Both streams, because a partial result is still part of the answer. */
    val visibleOutput: String
        get() = listOf(stdout.trim(), stderr.trim())
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(separator = "\n\n")
}

/**
 * Encoding for the console history that survives a restart.
 *
 * The history is bounded on purpose: a console is a scratch pad, not a log
 * archive, and an unbounded preference grows with every `dumpsys`. Keeping the
 * last [MAX_ENTRIES] runs is enough to compare two commands after a reboot.
 */
object ConsoleLog {

    const val MAX_ENTRIES = 40

    /**
     * `dumpsys` can print hundreds of kilobytes. The screen shows 6000
     * characters, so keeping more than this in the preferences only makes the
     * next launch slower.
     */
    private const val MAX_STREAM_CHARS = 8_000

    fun encode(runs: List<ConsoleRun>): String {
        val array = JSONArray()
        runs.takeLast(MAX_ENTRIES).forEach { run ->
            array.put(
                JSONObject().apply {
                    put("command", run.command)
                    put("stdout", run.stdout.take(MAX_STREAM_CHARS))
                    put("stderr", run.stderr.take(MAX_STREAM_CHARS))
                    put("exitCode", run.exitCode)
                    put("durationMs", run.durationMs)
                    put("atMillis", run.atMillis)
                },
            )
        }
        return array.toString()
    }

    /**
     * Reads what an older build or a partial write left behind.
     *
     * A malformed row is skipped, not fatal: losing one command is better than
     * losing the whole history because one value was written as a string.
     */
    fun decode(raw: String?): List<ConsoleRun> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val row = array.optJSONObject(index) ?: return@mapNotNull null
                val command = row.optString("command").trim()
                if (command.isEmpty()) {
                    null
                } else {
                    ConsoleRun(
                        command = command,
                        stdout = row.optString("stdout"),
                        stderr = row.optString("stderr"),
                        exitCode = row.optInt("exitCode", 0),
                        durationMs = row.optLong("durationMs", 0L).coerceAtLeast(0L),
                        atMillis = row.optLong("atMillis", 0L).coerceAtLeast(0L),
                    )
                }
            }
        }.getOrDefault(emptyList()).takeLast(MAX_ENTRIES)
    }
}

/** A shell command duration in a form a person can compare at a glance. */
fun formatDuration(milliseconds: Long, locale: Locale = Locale.getDefault()): String {
    val ms = milliseconds.coerceAtLeast(0L)
    return when {
        ms < 1_000L -> "$ms ms"
        ms < 60_000L -> String.format(locale, "%.1f s", ms / 1_000.0)
        else -> String.format(locale, "%d min %02d s", ms / 60_000L, (ms % 60_000L) / 1_000L)
    }
}
