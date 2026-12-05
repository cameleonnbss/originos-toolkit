package dev.cameleonnbss.originostoolkit.core.shell

import android.content.Context
import android.os.Binder
import android.os.Parcel
import java.io.BufferedReader
import java.io.InputStreamReader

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
        val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
        val code = process.waitFor()
        ShellProtocol.encode(code, output)
    }.getOrElse { error ->
        ShellProtocol.encode(
            ShellProtocol.EXIT_FAILURE,
            error.message ?: error::class.java.simpleName,
        )
    }

    /** "uid=2000(shell) ..." — lets the app prove the identity it was lent. */
    private fun identity(): String = runCatching {
        BufferedReader(InputStreamReader(ProcessBuilder("id").start().inputStream))
            .use { it.readText() }
            .trim()
    }.getOrElse { "unknown" }
}
