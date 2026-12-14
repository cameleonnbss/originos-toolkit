package dev.cameleonnbss.originostoolkit

import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.RestoreNotice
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
class RestoreNoticeTest {

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = JSONObject(File(dir, "awesome.json").readText()),
        )
    }

    private class Shell : ShellRunner {
        val values = mutableMapOf(
            "show_touches" to "0",
            "status_bar_show_battery_percent" to "0",
            "time_12_24" to "12",
        )
        override val label = "restore fake"
        override val level = AccessLevel.SHELL
        override val canWrite = true
        override fun isAvailable() = true
        override fun exec(call: ShellCall): ShellResult {
            val command = call.render()
            val parts = command.split(' ')
            return when {
                parts.size >= 4 && parts[1] == "get" ->
                    ShellResult(command, stdout = "${values[parts[3]].orEmpty()}\n")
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

    private class Provider(private val shell: Shell) : RunnerProvider {
        override val active: ShellRunner get() = shell
        override val state = ShizukuState(binderAlive = true, permissionGranted = true)
    }

    private class Journal : JournalStore {
        private val rows = mutableListOf<JournalEntry>()
        override fun load() = rows.toList()
        override fun save(entries: List<JournalEntry>) {
            rows.clear()
            rows += entries
        }
    }

    private class Snapshots : SnapshotStore {
        val rows = mutableListOf<ConfigSnapshot>()
        override fun load() = rows.toList()
        override fun record(label: String, journal: List<JournalEntry>) {
            rows += ConfigSnapshot(
                id = "s${rows.size}",
                at = "2026-12-14T12:00:00",
                label = label,
                entries = journal.map { ConfigSnapshot.Entry(it.tweakId, it.name) },
            )
        }
    }

    @Test
    fun theNoticeNamesThreeTweaksAndCountsTheRest() {
        val snapshot = ConfigSnapshot(
            id = "s",
            at = "",
            label = "",
            entries = listOf(
                ConfigSnapshot.Entry("a", "Un"),
                ConfigSnapshot.Entry("b", "Deux"),
                ConfigSnapshot.Entry("c", "Trois"),
                ConfigSnapshot.Entry("d", "Quatre"),
            ),
        )
        val notice = RestoreNotice.from(snapshot)
        assertEquals(listOf("Un", "Deux", "Trois"), notice.names)
        assertEquals(1, notice.hiddenCount)
        assertEquals(4, notice.count)
    }

    @Test
    fun undoingFromTheNotificationPutsTheOldConfigurationBack() {
        val shell = Shell()
        val snapshots = Snapshots()
        val engine = TweakEngine(Provider(shell), Journal(), snapshots = snapshots)
        val ids = listOf("show-touches", "show-battery-percentage", "clock-24-hour")
        val tweaks = ids.map { requireNotNull(catalog.tweak(it)) }
        tweaks.forEach { assertTrue(engine.apply(it).ok) }
        assertEquals(listOf("1", "1", "24"), listOf(
            shell.values["show_touches"],
            shell.values["status_bar_show_battery_percent"],
            shell.values["time_12_24"],
        ))

        // The notification's undo id is the "Avant Tout restaurer" snapshot.
        val target = requireNotNull(snapshots.rows.firstOrNull { it.entries.isEmpty() })
        assertTrue(engine.restoreSnapshot(target, catalog).ok)
        assertEquals(listOf("0", "0", "12"), listOf(
            shell.values["show_touches"],
            shell.values["status_bar_show_battery_percent"],
            shell.values["time_12_24"],
        ))
        val before = requireNotNull(snapshots.rows.lastOrNull { it.label == "Avant Tout restaurer" })
        assertEquals(3, before.entries.size)
        assertEquals(3, RestoreNotice.from(before).count)

        // This is exactly what RestoreUndoReceiver does with the stored id.
        assertTrue(engine.restoreSnapshot(before, catalog).ok)
        assertEquals(listOf("1", "1", "24"), listOf(
            shell.values["show_touches"],
            shell.values["status_bar_show_battery_percent"],
            shell.values["time_12_24"],
        ))
    }
}
