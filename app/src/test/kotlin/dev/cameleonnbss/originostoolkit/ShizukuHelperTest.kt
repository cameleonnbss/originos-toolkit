package dev.cameleonnbss.originostoolkit

import android.content.ComponentName
import android.content.Context
import android.os.Binder
import android.os.Parcel
import dev.cameleonnbss.originostoolkit.core.shell.ShellBinder
import dev.cameleonnbss.originostoolkit.core.shell.ShellProtocol
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuShell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The client half of Shizuku's user service, without a phone.
 *
 * Issue #12 was a helper that never answered: every later command waited out
 * its timeout and failed with the same "still starting" sentence. These tests
 * drive the real [ShizukuShell] state machine with a fake bind, so a cold bind
 * that answers late, never answers, or answers with no binder is proven here.
 */
@RunWith(RobolectricTestRunner::class)
class ShizukuHelperTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private class FakeHelperBinder : Binder() {
        val commands = mutableListOf<String>()

        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code == ShellProtocol.TRANSACTION_EXEC) {
                data.enforceInterface(ShellProtocol.DESCRIPTOR)
                commands += data.readString().orEmpty()
                reply?.writeNoException()
                reply?.writeString(ShellProtocol.encode(0, "ok"))
                return true
            }
            return super.onTransact(code, data, reply, flags)
        }
    }

    /** The helper's wait refuses to block the main thread, as android's Looper is. */
    private fun <T> offMain(block: () -> T): T {
        var outcome: Result<T>? = null
        val worker = Thread({ outcome = runCatching(block) }, "helper-test")
        worker.start()
        worker.join(10_000)
        assertFalse("worker did not finish", worker.isAlive)
        return requireNotNull(outcome).getOrThrow()
    }

    @Test
    fun aSlowColdBindIsAwaitedAndTheCommandRuns() {
        val binder = FakeHelperBinder()
        var binds = 0
        val name = ComponentName(context.packageName, ShellBinder::class.java.name)
        val shell = ShizukuShell(
            context = context,
            connectTimeoutMs = 2_000,
            restartTimeoutMs = 2_000,
            pollMs = 10,
            nowMs = { System.nanoTime() / 1_000_000L },
            ready = { true },
            bindService = { _, connection ->
                binds++
                Thread {
                    Thread.sleep(150)
                    connection.onServiceConnected(name, binder)
                }.start()
            },
            unbindService = { _, _ -> },
        )

        val result = offMain { shell.exec("echo hello") }

        assertEquals(0, result.code)
        assertEquals("ok", result.stdout)
        assertEquals(1, binds)
        assertEquals(listOf("echo hello"), binder.commands)
    }

    @Test
    fun aBindThatNeverCallsBackRecordsTheTimeoutAndClearsTheBind() {
        var binds = 0
        val shell = ShizukuShell(
            context = context,
            connectTimeoutMs = 80,
            restartTimeoutMs = 80,
            pollMs = 10,
            nowMs = { System.nanoTime() / 1_000_000L },
            ready = { true },
            bindService = { _, _ -> binds++ },
            unbindService = { _, _ -> },
        )

        assertFalse(offMain { shell.restartHelper() })
        val reason = shell.lastError
        assertNotNull(reason)
        assertTrue(reason.orEmpty().contains("did not answer"))

        // The old code left the bind flag set, so this second attempt was a
        // silent no-op and waited out the timeout again. It must really bind.
        assertFalse(offMain { shell.restartHelper() })
        assertEquals(2, binds)
    }

    @Test
    fun aNullBinderStopsWaitingAtOnceAndKeepsTheReason() {
        var binds = 0
        val shell = ShizukuShell(
            context = context,
            connectTimeoutMs = 5_000,
            restartTimeoutMs = 5_000,
            pollMs = 10,
            nowMs = { System.nanoTime() / 1_000_000L },
            ready = { true },
            bindService = { _, connection ->
                binds++
                connection.onServiceConnected(null, null)
            },
            unbindService = { _, _ -> },
        )

        val started = System.nanoTime()
        val ok = offMain { shell.restartHelper() }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000

        assertFalse(ok)
        assertTrue("waited ${elapsedMs}ms instead of returning at once", elapsedMs < 1_500)
        assertTrue(shell.lastError.orEmpty().contains("no binder"))
        assertEquals(1, binds)
    }

    @Test
    fun whenShizukuIsNotReadyTheRestartNamesThatReason() {
        val shell = ShizukuShell(
            context = context,
            nowMs = { System.nanoTime() / 1_000_000L },
            ready = { false },
            bindService = { _, _ -> throw AssertionError("must not bind while Shizuku is off") },
            unbindService = { _, _ -> },
        )

        assertFalse(offMain { shell.restartHelper() })
        assertTrue(shell.lastError.orEmpty().contains("not running"))
    }
}
