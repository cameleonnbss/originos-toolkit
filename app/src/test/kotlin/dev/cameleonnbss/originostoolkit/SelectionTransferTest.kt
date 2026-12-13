package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.ProfileFileCodec
import dev.cameleonnbss.originostoolkit.core.ProfileKind
import dev.cameleonnbss.originostoolkit.core.SelectionNote
import dev.cameleonnbss.originostoolkit.core.SelectionTransfer
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A settings store that behaves like `settings get/put/delete system`. */
private class StatefulSettings(initial: Map<String, String> = emptyMap()) : ShellRunner {
    val values = initial.toMutableMap()
    override val label = "stateful settings"
    override val level = AccessLevel.SETTINGS
    override val canWrite = true

    override fun isAvailable() = true

    override fun exec(call: ShellCall): ShellResult {
        val argv = (call as? ShellCall.Argv)?.argv
            ?: return ShellResult(call.render(), stderr = "not a settings call", code = 1)
        val command = call.render()
        if (argv.size < 4 || argv[0] != "settings" || argv[2] != "system") {
            return ShellResult(command, stderr = "not a system settings call", code = 1)
        }
        val key = argv[3]
        return when (argv[1]) {
            "get" -> ShellResult(command, stdout = values[key] ?: "null")
            "put" -> {
                values[key] = argv.getOrNull(4).orEmpty()
                ShellResult(command)
            }
            "delete" -> {
                values.remove(key)
                ShellResult(command)
            }
            else -> ShellResult(command, stderr = "unsupported", code = 1)
        }
    }
}

private class SettingsProvider(private val runner: StatefulSettings) : RunnerProvider {
    override val active: ShellRunner get() = runner
    override val state = ShizukuState(binderAlive = true, permissionGranted = true)
}

private class SelectionJournal : JournalStore {
    private var entries: List<JournalEntry> = emptyList()
    override fun load(): List<JournalEntry> = entries
    override fun save(entries: List<JournalEntry>) {
        this.entries = entries
    }
}

class SelectionTransferTest {

    private fun settingTweak(id: String, key: String, value: String) = Tweak(
        id = id,
        name = id.replace('-', ' '),
        category = "system",
        summary = "for tests",
        details = "for tests",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(Action("settings_put", mapOf("ns" to "system", "key" to key, "value" to value))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private fun shellTweak() = Tweak(
        id = "shell-tweak",
        name = "Shell tweak",
        category = "system",
        summary = "for tests",
        details = "for tests",
        risk = Risk.LOW,
        requires = Requirement.SHIZUKU,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(Action("pm_disable", mapOf("pkg" to "com.example"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val showTouches = settingTweak("show-touches", "show_touches", "1")
    private val rotation = settingTweak("auto-rotate-off", "accelerometer_rotation", "0")
    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = emptyList(),
        tweaks = listOf(showTouches, rotation, shellTweak()),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    @Test
    fun `the exported selection is the same list on a different state`() {
        // State A: two settings already have non-default values.
        val firstSettings = StatefulSettings(
            mapOf("show_touches" to "0", "accelerometer_rotation" to "1"),
        )
        val firstEngine = TweakEngine(SettingsProvider(firstSettings), SelectionJournal())
        assertTrue(firstEngine.apply(showTouches).ok)
        assertTrue(firstEngine.apply(rotation).ok)
        val expected = firstEngine.journal.map { it.tweakId }
        assertEquals(listOf(showTouches.id, rotation.id), expected)

        // The real file on disk, not an in-memory shortcut.
        val file = File.createTempFile("originos-selection-", ".json")
        try {
            file.writeText(ProfileFileCodec.encode(SelectionTransfer.export(firstEngine.journal)))
            val raw = file.readText()
            val decoded = ProfileFileCodec.decode(raw) as ProfileFileCodec.Result.Ok
            assertEquals(ProfileKind.SELECTION, decoded.profile.kind)
            assertEquals(expected, decoded.profile.tweakIds)

            // State B: a fresh phone state with the opposite values and an empty
            // journal. Importing must rebuild exactly the exported selection.
            val secondSettings = StatefulSettings(
                mapOf("show_touches" to "0", "accelerometer_rotation" to "1"),
            )
            val secondEngine = TweakEngine(SettingsProvider(secondSettings), SelectionJournal())
            assertTrue(secondEngine.journal.isEmpty())

            val report = SelectionTransfer.apply(
                profile = decoded.profile,
                catalog = catalog,
                canRun = secondEngine::canRun,
                isApplied = secondEngine::isApplied,
                run = secondEngine::apply,
            )
            assertEquals(2, report.applied.size)
            assertEquals(0, report.ignored.size)
            assertEquals(0, report.refused.size)
            assertEquals(expected, secondEngine.journal.map { it.tweakId })
            assertEquals("1", secondSettings.values["show_touches"])
            assertEquals("0", secondSettings.values["accelerometer_rotation"])
        } finally {
            file.delete()
        }
    }

    @Test
    fun `the report separates applied ignored and refused`() {
        val settings = StatefulSettings(mapOf("show_touches" to "0"))
        val engine = TweakEngine(SettingsProvider(settings), SelectionJournal())
        assertTrue(engine.apply(showTouches).ok)

        val imported = ProfileFileCodec.selection(
            listOf(showTouches.id, rotation.id, "shell-tweak", "from-a-newer-catalog"),
        )
        val report = SelectionTransfer.apply(
            profile = imported,
            catalog = catalog,
            canRun = engine::canRun,
            isApplied = engine::isApplied,
            run = engine::apply,
        )

        assertEquals(listOf(rotation.id), report.applied.map { it.id })
        assertEquals(listOf(showTouches.id, "from-a-newer-catalog"), report.ignored.map { it.id })
        assertEquals(
            SelectionNote.ALREADY_APPLIED,
            report.ignored.first { it.id == showTouches.id }.note,
        )
        assertEquals(
            SelectionNote.NOT_IN_CATALOG,
            report.ignored.first { it.id == "from-a-newer-catalog" }.note,
        )
        assertEquals(listOf("shell-tweak"), report.refused.map { it.id })
        assertEquals(SelectionNote.NEEDS_ACCESS, report.refused.single().note)
        assertEquals(4, report.total)
    }

    @Test
    fun `an older profile file defaults to the profile kind`() {
        val raw = """
            {"format":"${ProfileFileCodec.FORMAT}","version":1,"name":"Gaming","tweaks":["show-touches"]}
        """.trimIndent()
        val decoded = ProfileFileCodec.decode(raw) as ProfileFileCodec.Result.Ok
        assertEquals(ProfileKind.PROFILE, decoded.profile.kind)
    }

    @Test
    fun `a selection with no applied tweak is empty and encodable`() {
        val file = ProfileFileCodec.selection(emptyList())
        assertEquals(ProfileKind.SELECTION, file.kind)
        assertTrue(file.tweakIds.isEmpty())
    }
}
