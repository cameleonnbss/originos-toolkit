package dev.cameleonnbss.originostoolkit

import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.ModificationStore
import dev.cameleonnbss.originostoolkit.core.SnapshotStore
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SafetySnapshotTest {

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = JSONObject(File(dir, "awesome.json").readText()),
        )
    }

    private class SettingsShell : ShellRunner {
        val values = mutableMapOf(
            "show_touches" to "0",
            "status_bar_show_battery_percent" to "0",
            "time_12_24" to "12",
        )
        override val label = "snapshot fake"
        override val level = AccessLevel.SHELL
        override val canWrite = true
        override fun isAvailable() = true

        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            val parts = command.split(' ')
            return when {
                parts.size >= 4 && parts[1] == "get" -> {
                    val key = parts[3]
                    ShellResult(command, stdout = "${values[key].orEmpty()}\n")
                }
                parts.size >= 5 && parts[1] == "put" -> {
                    values[parts[3]] = parts[4]
                    ShellResult(command)
                }
                parts.size >= 4 && parts[1] == "delete" -> {
                    values.remove(parts[3])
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

    private class MemoryJournal : JournalStore {
        private val rows = mutableListOf<JournalEntry>()
        override fun load() = rows.toList()
        override fun save(entries: List<JournalEntry>) {
            rows.clear()
            rows += entries
        }
    }

    private class MemoryHistory : ModificationStore {
        private val rows = mutableListOf<Modification>()
        override fun load() = rows.toList()
        override fun append(entry: Modification) {
            rows += entry
        }
    }

    private class MemorySnapshots : SnapshotStore {
        private val rows = mutableListOf<ConfigSnapshot>()
        override fun load() = rows.toList()
        override fun record(label: String, journal: List<JournalEntry>) {
            rows += ConfigSnapshot(
                id = "snap-${rows.size}",
                at = "2026-12-14T21:00:00",
                label = label,
                entries = journal.map { ConfigSnapshot.Entry(it.tweakId, it.name) },
            )
            while (rows.size > 10) rows.removeAt(0)
        }
    }

    @Test
    fun aSnapshotBeforeTheFirstTweakRestoresAllThreeAndRecordsItsUndo() {
        val shell = SettingsShell()
        val snapshots = MemorySnapshots()
        val history = MemoryHistory()
        val engine = TweakEngine(Provider(shell), MemoryJournal(), history, snapshots)
        val ids = listOf("show-touches", "show-battery-percentage", "clock-24-hour")
        val tweaks = ids.map { requireNotNull(catalog.tweak(it)) }

        tweaks.forEach { assertTrue(engine.apply(it).ok) }
        assertEquals(listOf("1", "1", "24"), listOf(
            shell.values["show_touches"],
            shell.values["status_bar_show_battery_percent"],
            shell.values["time_12_24"],
        ))

        // The memory store appends in order; the first point was taken before
        // the first apply and is therefore empty.
        val beforeFirst = snapshots.load().first()
        assertTrue(beforeFirst.entries.isEmpty())

        val result = engine.restoreSnapshot(beforeFirst, catalog)
        assertTrue(result.ok)
        assertEquals(listOf("0", "0", "12"), listOf(
            shell.values["show_touches"],
            shell.values["status_bar_show_battery_percent"],
            shell.values["time_12_24"],
        ))
        assertEquals(emptyList<String>(), engine.journal.map { it.tweakId })
        val restore = history.load().last()
        assertEquals(ModificationKind.RESTORE, restore.kind)
        assertTrue(restore.undoActions.isNotEmpty())
        val undoSnapshot = snapshots.load().last()
        assertEquals("Avant Tout restaurer", undoSnapshot.label)
        assertEquals(3, undoSnapshot.entries.size)
    }
}
