package dev.cameleonnbss.originostoolkit.core.shell

import android.content.Context
import android.os.Binder
import android.os.Parcel
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Runs commands as the user Shizuku started this object with.
 *
 * When Shizuku binds a *user service*, it does not bind an Android `Service`.
 * It starts a bare `app_process`, loads this class out of the app's own APK,
 * instantiates it with `newInstance()` and casts the result to [android.os.IBinder]
 * — `onCreate`, `onBind` and `attachBaseContext` are never called. Anything that
 * is not itself an `IBinder` throws `ClassCastException` inside Shizuku's
 * starter, the helper exits, and the app waits forever for a connection that
 * cannot arrive. So this class extends [Binder] directly and overrides
 * [onTransact]; that is the whole contract.
 *
 * Shizuku looks for a public `Context` constructor first and falls back to a
 * public no-argument one, so both are provided. Neither may disappear in a
 * release build: `app/proguard-rules.pro` pins them, because Shizuku resolves
 * this class by name from the installed package.
 *
 * That identity cannot read `/data/data`, cannot mount filesystems and cannot
 * touch verified boot, which is exactly why the project uses it instead of
 * asking for root.
 *
 * The transport is the manual Binder protocol in [ShellProtocol] rather than
 * AIDL, so the build does not depend on the native `aidl` binary.
 */
class ShellBinder(@Suppress("UNUSED_PARAMETER") context: Context?) : Binder() {

    /** Used by Shizuku when it cannot resolve the `Context` constructor. */
    @Suppress("unused")
    constructor() : this(null)

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        // Shizuku's destroy: a one-way kill. There is nothing to answer, and
        // ignoring it leaves an orphaned uid-2000 process behind on every
        // upgrade, so it is handled before any token check.
        if (code == ShellProtocol.TRANSACTION_DESTROY) {
            System.exit(0)
            return true
        }

        return when (code) {
            ShellProtocol.TRANSACTION_EXEC -> {
                data.enforceInterface(ShellProtocol.DESCRIPTOR)
                val command = data.readString().orEmpty()
                reply?.writeNoException()
                reply?.writeString(runCommand(command))
                true
            }

            ShellProtocol.TRANSACTION_WHOAMI -> {
                data.enforceInterface(ShellProtocol.DESCRIPTOR)
                reply?.writeNoException()
                reply?.writeString(identity())
                true
            }

            else -> super.onTransact(code, data, reply, flags)
        }
    }

    private fun runCommand(command: String): String = runCatching {
        val process = ProcessBuilder("sh", "-c", command)
            // Merged on purpose: reading one pipe while the other fills up is the
            // classic way an exec helper deadlocks.
            .redirectErrorStream(true)
            .start()

        // The output is drained on its own thread so the wait below can be
        // bounded. Reading it inline would block for as long as the command
        // runs, and a command that never returns (a daemon in the foreground,
        // a tool waiting on stdin) would hold this process — and with it every
        // later command in the app, since the app waits on the binder — forever.
        val output = StringBuilder()
        var overflow = false
        val drain = Thread {
            runCatching {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    val buffer = CharArray(8_192)
                    while (true) {
                        val read = reader.read(buffer)
                        if (read < 0) break
                        synchronized(output) {
                            // Keep draining past the cap even once we stop
                            // storing: a full pipe would block the command and
                            // turn a chatty `dumpsys` into a timeout.
                            if (output.length < ShellProtocol.MAX_OUTPUT_CHARS) {
                                output.append(buffer, 0, read)
                            } else {
                                overflow = true
                            }
                        }
                    }
                }
            }
        }
        drain.isDaemon = true
        drain.start()

        val finished = process.waitFor(ShellProtocol.COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            // Give it a moment to die politely, then insist: a shell that ignores
            // SIGTERM must not outlive the answer.
            if (!process.waitFor(2, TimeUnit.SECONDS)) process.destroyForcibly()
            val partial = synchronized(output) { output.toString() }.truncationNote(overflow)
            return ShellProtocol.encode(
                ShellProtocol.EXIT_TIMEOUT,
                partial + ShellProtocol.TIMEOUT_MARKER +
                    ShellProtocol.COMMAND_TIMEOUT_SECONDS + " s",
            )
        }

        // The process is gone; let the drain finish flushing what it read.
        drain.join(1_000)
        val text = synchronized(output) { output.toString() }.truncationNote(overflow)
        ShellProtocol.encode(process.exitValue(), text)
    }.getOrElse { error ->
        ShellProtocol.encode(
            ShellProtocol.EXIT_FAILURE,
            error.message ?: error::class.java.simpleName,
        )
    }

    /**
     * Says so in the output when the cap was hit, rather than handing back a
     * string that looks complete and quietly stops halfway through a line.
     */
    private fun String.truncationNote(overflow: Boolean): String =
        if (overflow) this + "\n\n[output stopped at " + ShellProtocol.MAX_OUTPUT_CHARS + " characters]" else this

    /** "uid=2000(shell) ..." — lets the app prove the identity it was lent. */
    private fun identity(): String = runCatching {
        BufferedReader(InputStreamReader(ProcessBuilder("id").start().inputStream))
            .use { it.readText() }
            .trim()
    }.getOrElse { "unknown" }
}
