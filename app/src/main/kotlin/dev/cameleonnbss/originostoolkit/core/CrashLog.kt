package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.os.Build
import dev.cameleonnbss.originostoolkit.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The last fatal exception, written down so the app can show it back.
 *
 * A crash that kills the process before the first frame is, from the outside,
 * just "it does not open": there is no screen to read, and asking the person
 * holding the phone for a logcat is not a bug report. This writes the trace to
 * the app's own files directory from inside the uncaught-exception handler, and
 * the next launch offers it to the user — one tap copies it.
 *
 * Strictly best effort: every call is wrapped, because a handler that throws
 * while handling a crash replaces the crash with a mystery.
 */
object CrashLog {

    private const val FILE = "last-crash.txt"

    /** Enough for the stack plus the header; a trace is not an essay. */
    private const val MAX_CHARS = 6000

    @Volatile
    private var installed = false

    /** Chains onto whatever handler was already installed (the default one). */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { record(app, thread, error) }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                System.exit(1)
            }
        }
    }

    /** The report from the previous run, or null when the app ended cleanly. */
    fun read(context: Context): String? = runCatching {
        val file = file(context)
        if (!file.exists()) return null
        file.readText().takeIf { it.isNotBlank() }
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun record(context: Context, thread: Thread, error: Throwable) {
        val trace = StringWriter().also { writer -> error.printStackTrace(PrintWriter(writer)) }.toString()
        val header = buildString {
            append("OriginOS Toolkit ").append(BuildConfig.VERSION_NAME)
            append(" (").append(BuildConfig.VERSION_CODE).append(")")
            append(" · Android ").append(Build.VERSION.RELEASE)
            append(" · ").append(Build.MODEL)
            append('\n')
            append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
            append(" · thread ").append(thread.name)
            append("\n\n")
        }
        file(context).writeText((header + trace).take(MAX_CHARS))
    }

    private fun file(context: Context): File = File(context.filesDir, FILE)
}
