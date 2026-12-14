package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.ModificationStore
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Three tweaks are live. Undoing the middle row must restore only its value:
 * the first and the third keep what they applied, and the journal still lists
 * both of them.
 */
class SingleJournalUndoTweakTest {

    private class ThreeKeyShell : ShellRunner {
        val values = mutableMapOf("a" to "10", "b" to "20", "c" to "30")
        override val label = "three keys"
        override val level = AccessLevel.SHELL
        override val canWrite = true
        override fun isAvailable() = true

        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            val get = Regex("settings get system ([abc])").find(command)
            if (get != null) {
                return ShellResult(command, stdout = values[get.groupValues[1]].orEmpty() + "\n")
            }
            val put = Regex("settings put system ([abc]) (\\S+)").find(command)
            if (put != null) {
                values[put.groupValues[1]] = put.groupValues[2]
                return ShellResult(command)
            }
            return ShellResult(command)
        }
    }

    private class Provider(private val shell: ShellRunner) : RunnerProvider {
        override val active: ShellRunner get() = shell
        override val state = ShizukuState(binderAlive = true, permissionGranted = true)
    }

    private class Journal : JournalStore {
        var entries: List<JournalEntry> = emptyList()
        override fun load(): List<JournalEntry> = entries
        override fun save(entries: List<JournalEntry>) {
            this.entries = entries
        }
    }

    private class History : ModificationStore {
        val rows = mutableListOf<Modification>()
        override fun load(): List<Modification> = rows.toList()
        override fun append(entry: Modification) {
            rows += entry
        }
    }

    private fun tweak(key: String) = Tweak.fromJson(
        JSONObject(
            """
            {
              "id": "$key",
              "name": "Tweak $key",
              "category": "system",
              "summary": "Fixture",
              "details": "Fixture",
              "risk": "low",
              "requires": "shizuku",
              "originOs": ["originos4"],
              "actions": [
                {"op":"settings_put","ns":"system","key":"$key","value":"99"}
              ]
            }
            """.trimIndent(),
        ),
    )

    @Test
    fun `undoing the second row leaves the first and the third applied`() {
        val shell = ThreeKeyShell()
        val journal = Journal()
        val history = History()
        val engine = TweakEngine(Provider(shell), journal, history, null)
        val first = tweak("a")
        val second = tweak("b")
        val third = tweak("c")

        assertTrue(engine.apply(first).ok)
        assertTrue(engine.apply(second).ok)
        assertTrue(engine.apply(third).ok)
        assertEquals(mapOf("a" to "99", "b" to "99", "c" to "99"), shell.values)

        val middleRow = engine.modifications().first { it.tweakId == "b" }
        assertEquals(ModificationKind.APPLY, middleRow.kind)
        assertEquals("20", middleRow.oldValue)

        val undo = engine.undoModification(middleRow, second)
        assertTrue(undo.errors.toString(), undo.ok)

        assertEquals("99", shell.values["a"])
        assertEquals("20", shell.values["b"])
        assertEquals("99", shell.values["c"])
        assertEquals(setOf("a", "c"), engine.journal.map { it.tweakId }.toSet())
        assertFalse(engine.journal.any { it.tweakId == "b" })

        assertEquals(ModificationKind.UNDO, history.rows.last().kind)
        assertEquals("b", history.rows.last().tweakId)
        assertEquals("99", history.rows.last().oldValue)
        assertEquals("20", history.rows.last().newValue)
    }
}
