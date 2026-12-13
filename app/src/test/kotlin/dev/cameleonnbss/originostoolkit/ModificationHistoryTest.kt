package dev.cameleonnbss.originostoolkit

import android.content.Context
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.SharedPrefsJournalStore
import dev.cameleonnbss.originostoolkit.core.SharedPrefsModificationStore
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The history is only useful if it survives the process and can really restore
 * a value. This test applies, undoes from the row, then reads the log with a new
 * store — the same path a relaunch takes.
 */
@RunWith(RobolectricTestRunner::class)
class ModificationHistoryTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    @After
    fun clear() {
        context.getSharedPreferences(SharedPrefsJournalStore.FILE, Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences(SharedPrefsModificationStore.FILE, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private class StatefulShell : ShellRunner {
        var value = "0"
        override val label = "history fake"
        override val level = AccessLevel.SHELL
        override val canWrite = true
        override fun isAvailable() = true

        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            return when {
                command == "settings get system show_touches" -> ShellResult(command, stdout = "$value\n")
                command.startsWith("settings put system show_touches ") -> {
                    value = command.substringAfterLast(' ')
                    ShellResult(command)
                }
                command == "settings delete system show_touches" -> {
                    value = ""
                    ShellResult(command)
                }
                else -> ShellResult(command)
            }
        }
    }

    private class Provider(private val runner: ShellRunner) : RunnerProvider {
        override val active: ShellRunner get() = runner
        override val state = ShizukuState(binderAlive = true, permissionGranted = true)
    }

    private val tweak = Tweak.fromJson(
        JSONObject(
            """
            {
              "id": "show-touches",
              "name": "Show taps",
              "category": "input",
              "summary": "Draws a dot where you touch.",
              "details": "A system setting.",
              "risk": "low",
              "requires": "shizuku",
              "originOs": ["originos4"],
              "actions": [
                {"op":"settings_put","ns":"system","key":"show_touches","value":"1"}
              ]
            }
            """.trimIndent(),
        ),
    )

    @Test
    fun `apply undo and relaunch keep the whole story`() {
        val shell = StatefulShell()
        val journal: JournalStore = SharedPrefsJournalStore(context)
        val store = SharedPrefsModificationStore(context)
        val engine = TweakEngine(Provider(shell), journal, store)

        engine.apply(tweak)
        assertEquals("1", shell.value)
        val applied = engine.modifications().single()
        assertEquals(ModificationKind.APPLY, applied.kind)
        assertEquals("0", applied.oldValue)
        assertEquals("1", applied.newValue)
        assertTrue(applied.at.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}")))

        val undo = engine.undoModification(applied, tweak)
        assertTrue(undo.errors.toString(), undo.ok)
        assertEquals("0", shell.value)

        val afterUndo = newStore().load()
        assertEquals(2, afterUndo.size)
        assertEquals(ModificationKind.UNDO, afterUndo.last().kind)
        assertEquals("1", afterUndo.last().oldValue)
        assertEquals("0", afterUndo.last().newValue)

        // A new store is what the next launch constructs. Both rows are there,
        // newest first through the engine's presentation order.
        assertEquals(
            listOf(ModificationKind.UNDO, ModificationKind.APPLY),
            engine.modifications().map { it.kind },
        )
    }

    private fun newStore() = SharedPrefsModificationStore(context)

    @Test
    fun `reapply is a separate row and keeps the original inverse chain`() {
        val shell = StatefulShell()
        val engine = TweakEngine(Provider(shell), SharedPrefsJournalStore(context), newStore())

        engine.apply(tweak)
        engine.apply(tweak, force = true)
        val rows = engine.modifications()
        assertEquals(2, rows.size)
        assertEquals(ModificationKind.REAPPLY, rows.first().kind)
        assertEquals("1", rows.first().newValue)

        engine.revert(tweak, tweak.id)
        val afterRevert = engine.modifications()
        assertEquals(ModificationKind.REVERT, afterRevert.first().kind)
        // The forced reapply snapshotted "1" as the value to restore.
        assertEquals("1", shell.value)
    }
}
