package dev.cameleonnbss.originostoolkit.core.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.DeadObjectException
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import dev.cameleonnbss.originostoolkit.BuildConfig
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

data class ShizukuState(
    val binderAlive: Boolean = false,
    val permissionGranted: Boolean = false,
) {
    val ready: Boolean get() = binderAlive && permissionGranted
}

/**
 * Tracks the Shizuku binder so the UI can show an honest status.
 *
 * Shizuku can be started, killed and restarted at any moment by the user or by
 * Android, so the state is observed rather than cached.
 */
object ShizukuBridge {

    private val _state = MutableStateFlow(ShizukuState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    /** Called when the binder comes up, so the shell can bind its helper. */
    var onReady: (() -> Unit)? = null

    private var registered = false

    private val binderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDead = Shizuku.OnBinderDeadListener { refresh() }
    private val permissionResult =
        Shizuku.OnRequestPermissionResultListener { _, grantResult -> refresh(grantResult) }

    /** Idempotent: safe to call from Application.onCreate(). */
    fun register() {
        if (registered) return
        registered = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
            Shizuku.addRequestPermissionResultListener(permissionResult)
        }
        refresh()
    }

    fun requestPermission(requestCode: Int) {
        runCatching { Shizuku.requestPermission(requestCode) }
    }

    /** Shizuku manager version, or `null` when its binder does not answer. */
    fun managerVersion(): Int? = runCatching {
        if (Shizuku.pingBinder()) Shizuku.getVersion() else null
    }.getOrNull()

    /** The uid Shizuku's server runs as: 0 root, 2000 shell, null when absent. */
    fun managerUid(): Int? = runCatching {
        if (Shizuku.pingBinder()) Shizuku.getUid() else null
    }.getOrNull()

    fun refresh(grantResult: Int? = null) {
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = when {
            !alive -> false
            grantResult != null -> grantResult == PackageManager.PERMISSION_GRANTED
            else -> runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED) ==
                PackageManager.PERMISSION_GRANTED
        }
        _state.value = ShizukuState(binderAlive = alive, permissionGranted = granted)
        if (alive && granted) onReady?.invoke()
    }
}

/**
 * Runs commands as the `shell` user through a Shizuku *user service*.
 *
 * Shizuku does not let an app call `newProcess` directly; the supported way to
 * get shell privileges is to have Shizuku launch a class of yours in a process
 * it controls. [ShellBinder] is that class, and this class is the client side of
 * it.
 *
 * No root anywhere: the helper process runs as uid 2000, it dies with Shizuku,
 * and it can only do what `adb shell` could have done.
 */
class ShizukuShell internal constructor(
    private val context: Context,
    private val connectTimeoutMs: Long = HELPER_START_TIMEOUT_MS,
    private val restartTimeoutMs: Long = HELPER_START_TIMEOUT_MS,
    private val pollMs: Long = POLL_MS,
    private val nowMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val ready: () -> Boolean = { ShizukuBridge.state.value.ready },
    private val bindService: (Shizuku.UserServiceArgs, ServiceConnection) -> Unit = { args, conn ->
        Shizuku.bindUserService(args, conn)
    },
    private val unbindService: (Shizuku.UserServiceArgs, ServiceConnection) -> Unit = { args, conn ->
        Shizuku.unbindUserService(args, conn, true)
    },
) : ShellRunner {

    override val label: String = "Shizuku (shell uid 2000)"
    override val level: AccessLevel = AccessLevel.SHELL
    override val canWrite: Boolean = true

    @Volatile
    private var helper: IBinder? = null

    @Volatile
    private var bindRequested = false

    /** Why the last connection attempt failed, for the message the user sees. */
    @Volatile
    var lastError: String? = null
        private set

    private val lock = Any()

    private val args: Shizuku.UserServiceArgs
        get() = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellBinder::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            synchronized(lock) {
                if (service == null) {
                    // Shizuku hands back a null binder when the helper process
                    // died before it could return one. Silence here is what made
                    // this look like a hang, so record the reason.
                    helper = null
                    bindRequested = false
                    lastError = "Shizuku started its helper but the helper returned no binder."
                } else {
                    helper = service
                    bindRequested = true
                    lastError = null
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            synchronized(lock) {
                helper = null
                // Rebinding has to be allowed again. Leaving this true made every
                // later connect() a silent no-op after a Shizuku restart.
                bindRequested = false
            }
        }
    }

    /** Binds the helper process. Safe to call repeatedly; a no-op once bound. */
    fun connect() {
        synchronized(lock) {
            if (bindRequested || !isAvailable()) return
            // Claimed before the call so two callers cannot bind twice; rolled
            // back below if Shizuku refuses the request outright.
            bindRequested = true
            lastError = null
        }
        runCatching { bindService(args, connection) }.onFailure { error ->
            synchronized(lock) {
                bindRequested = false
                helper = null
                lastError = "Shizuku refused to start the helper: " +
                    (error.message ?: error::class.java.simpleName)
            }
        }
    }

    fun disconnect() {
        synchronized(lock) {
            if (!bindRequested) return
            bindRequested = false
            helper = null
        }
        runCatching { unbindService(args, connection) }
    }

    /** Forgets a dead binder so the next connect() genuinely rebinds. */
    private fun reset() {
        synchronized(lock) {
            helper = null
            bindRequested = false
        }
    }

    override fun isAvailable(): Boolean = ready()

    /**
     * Blocks until the helper answers or [timeoutMs] elapses.
     *
     * The bind is asynchronous: [connect] returns long before
     * [ServiceConnection.onServiceConnected] runs. Without this wait the very
     * first command after opening the app always failed with "still starting",
     * which is what the issue tracker reported.
     *
     * Only ever call this from a worker thread. [onServiceConnected] runs on the
     * main thread, so blocking there would guarantee the very callback being
     * waited for could never arrive: the app would freeze for the whole timeout
     * and then report a failure that was its own fault.
     */
    private fun awaitHelper(timeoutMs: Long): IBinder? {
        require(!isMainThread()) { "awaitHelper must not run on the main thread" }
        val deadline = nowMs() + timeoutMs
        while (true) {
            synchronized(lock) {
                helper?.let { return it }
                // The bind already ended without a binder (refusal, null binder
                // or a dropped connection). Waiting the full timeout would only
                // delay the error the user needs to see.
                if (!bindRequested) return null
            }
            if (nowMs() >= deadline) return null
            runCatching { Thread.sleep(pollMs) }
        }
    }

    /** connect() plus the bounded wait, for the retry path. */
    private fun reconnect(): IBinder? {
        if (!isAvailable()) return null
        connect()
        val service = awaitHelper(connectTimeoutMs)
        if (service == null) {
            // A bind that never calls back leaves `bindRequested` at true, and
            // every later connect() is then a silent no-op — the client waits
            // out its timeout forever. That is the "helper is still starting"
            // dead end of issue #12, arriving late. Drop the half-finished bind
            // so the next attempt genuinely starts one, and say so once.
            if (lastError == null) lastError = timeoutMessage(connectTimeoutMs)
            disconnect()
        }
        return service
    }

    /**
     * Drops whatever helper we have and starts a new one, waiting bounded.
     *
     * Only call from a worker thread: it blocks on the asynchronous bind. True
     * when the fresh helper answered; false leaves a reason in [lastError] and
     * releases the stuck bind so the next attempt is a real one.
     */
    fun restartHelper(): Boolean {
        disconnect()
        if (!isAvailable()) {
            lastError = "Shizuku is not running, or this app is not authorised yet."
            return false
        }
        connect()
        if (awaitHelper(restartTimeoutMs) != null) return true
        if (lastError == null) lastError = timeoutMessage(restartTimeoutMs)
        disconnect()
        return false
    }

    override fun exec(call: ShellCall): ShellResult {
        val command = call.render()

        if (!isAvailable()) {
            return ShellResult(
                command = command,
                stderr = "Shizuku is not running, or this app is not authorised yet.",
                code = 126,
            )
        }

        // The UI calls every command from a worker; if some future call site
        // forgets, say so plainly instead of waiting on a callback the main
        // thread is being denied.
        if (helper == null && isMainThread()) {
            return ShellResult(
                command = command,
                stderr = "Internal: a command was sent from the main thread while the " +
                    "shell helper was still binding. That is a bug in this build, not on " +
                    "your phone — please report it.",
                code = 126,
            )
        }

        val service = helper ?: reconnect()
        if (service == null) return unreachable(command)

        val attempt = runCatching { transact(service, ShellProtocol.TRANSACTION_EXEC, command) }
        attempt.getOrNull()?.let { return decode(command, it) }

        // The binder died mid-call — a Shizuku restart does that. Rebind once
        // rather than handing the user a dead end.
        reset()
        val revived = reconnect()
        if (revived == null) return unreachable(command, attempt.exceptionOrNull())

        return runCatching {
            decode(command, transact(revived, ShellProtocol.TRANSACTION_EXEC, command))
        }.getOrElse { error ->
            reset()
            ShellResult(command, stderr = explain(error), code = 126)
        }
    }

    /** Verifies the identity the helper actually runs as, for the UI to display. */
    fun whoami(): String = runCatching {
        val service = helper ?: reconnect() ?: return "unknown"
        transact(service, ShellProtocol.TRANSACTION_WHOAMI, null)
    }.getOrDefault("unknown")

    /**
     * One synchronous Binder round trip: write the token, write the argument,
     * read the exception slot, read the result. Passing a non-null reply parcel
     * is what makes `transact` block until the helper answers, so the engine can
     * stay synchronous like the CLI is.
     */
    private fun transact(service: IBinder, code: Int, command: String?): String =
        ShellProtocol.withParcels { data, reply ->
            ShellProtocol.writeToken(data)
            if (command != null) data.writeString(command)
            service.transact(code, data, reply, 0)
            reply.readException()
            reply.readString().orEmpty()
        }

    private fun decode(command: String, payload: String): ShellResult {
        val (code, output) = ShellProtocol.decode(payload)
        return ShellResult(
            command = command,
            stdout = output,
            // Keep failures visible in the result dialogs: `output` prefers stdout.
            stderr = if (code == 0) "" else output,
            code = code,
        )
    }

    /** The helper never answered: say what that means and what to do about it. */
    private fun unreachable(command: String, cause: Throwable? = null): ShellResult {
        val recorded = lastError
        val detail = when {
            recorded != null -> recorded
            cause != null -> explain(cause)
            else -> timeoutMessage(connectTimeoutMs)
        }
        return ShellResult(
            command = command,
            stderr = detail + "\n\nTap \"Restart the shell helper\" on Home, or restart " +
                "Shizuku (a reboot also clears a stuck helper), then tap again. " +
                "Everything that writes only the `system` settings namespace keeps " +
                "working meanwhile.",
            code = 126,
        )
    }

    private fun timeoutMessage(timeoutMs: Long): String =
        "Shizuku's shell helper did not answer within " +
            "${(timeoutMs / 1000L).coerceAtLeast(1L)} s."

    private fun explain(error: Throwable): String = when (error) {
        is DeadObjectException -> "Shizuku's helper died mid-command (Shizuku restarted)."
        is SecurityException -> "Shizuku refused the call: this app is no longer authorised."
        else -> error.message ?: error::class.java.simpleName
    }

    private fun isMainThread(): Boolean = Looper.myLooper() == Looper.getMainLooper()

    private companion object {
        /**
         * A cold helper process starts a whole `app_process`. The old 2.5 s
         * command wait killed slow phones mid-bind and made every retry fail
         * the same way (issue #12); give a cold start the same 8 s as an
         * explicit helper restart.
         */
        const val HELPER_START_TIMEOUT_MS = 8_000L

        const val POLL_MS = 40L
    }
}

/** What the engine needs from a shell source; swappable in unit tests. */
interface RunnerProvider {
    /** The best runner available right now. */
    val active: ShellRunner

    val state: ShizukuState
}

/**
 * Chooses the best runner available right now and reports what it can do.
 *
 * Shizuku first — it can do everything. Without it we fall back to
 * [SettingsShell], which is not a degraded read-only mode: it really applies
 * and reverts the tweaks that live in the `system` namespace. [LocalShell] only
 * gets a turn when neither is usable.
 */
class ShellProvider(
    private val context: Context,
    private val local: LocalShell = LocalShell(),
) : RunnerProvider {

    private val shizuku = ShizukuShell(context)
    private val settings = SettingsShell(context)

    /** True when we are running entirely without Shizuku. */
    val shizukuFree: Boolean get() = !shizuku.isAvailable()

    override val active: ShellRunner
        get() = when {
            shizuku.isAvailable() -> shizuku
            settings.canWrite || settings.isAvailable() -> settings
            else -> local
        }

    override val state: ShizukuState get() = ShizukuBridge.state.value

    fun connect() = shizuku.connect()

    fun disconnect() = shizuku.disconnect()

    /** Why the last helper connection failed, or `null` when it did not. */
    val helperError: String? get() = shizuku.lastError

    /** Drops a stuck helper and starts a new one. Worker thread only. */
    fun restartHelper(): Boolean = shizuku.restartHelper()

    /** "uid=2000(shell)" when the helper is up, so the UI can prove it. */
    fun shellIdentity(): String = shizuku.whoami()
}
