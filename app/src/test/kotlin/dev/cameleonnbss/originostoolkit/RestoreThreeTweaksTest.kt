package dev.cameleonnbss.originostoolkit

import android.content.Context
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.TweakUndo
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.core.model.Tweak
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A system-settings store with a real previous value for each key. */
internal class ThreeKeySettings(initial: Map<String, String>) : ShellRunner {
    val values = initial.toMutableMap()
    override val label = "three-key settings"
    override val level = AccessLevel.SHELL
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

internal class ThreeKeyProvider(private val runner: ThreeKeySettings) : RunnerProvider {
    override val active: ShellRunner get() = runner
    override val state = ShizukuState(binderAlive = true, permissionGranted = true)
}

internal class ThreeKeyJournal : JournalStore {
    private var entries: List<JournalEntry> = emptyList()
    override fun load(): List<JournalEntry> = entries
    override fun save(entries: List<JournalEntry>) {
        this.entries = entries
    }
}

/**
 * The undo proof uses three real system-settings tweaks from the shipped
 * catalog. Each one must put its own old value back, and the summary must
 * name it. The fake runner advertises SHELL so it can run both the public-key
 * tweak and the two private-key ones.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-rFR-w400dp")
class RestoreThreeTweaksTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = JSONObject(File(dir, "awesome.json").readText()),
        )
    }

    private data class Case(
        val id: String,
        val key: String,
        val old: String,
        val new: String,
    )

    private val cases = listOf(
        Case("show-touches", "show_touches", "0", "1"),
        Case("show-battery-percentage", "status_bar_show_battery_percent", "0", "1"),
        Case("clock-24-hour", "time_12_24", "12", "24"),
    )

    @Test
    fun `three reversible tweaks restore their exact previous values`() {
        val settings = ThreeKeySettings(cases.associate { it.key to it.old })
        val engine = TweakEngine(ThreeKeyProvider(settings), ThreeKeyJournal())
        val undo = TweakUndo(engine, catalog, context)

        cases.forEach { case ->
            val tweak = requireNotNull(catalog.tweak(case.id))
            assertTrue("${case.id} should apply", engine.apply(tweak).ok)
            assertEquals(case.new, settings.values[case.key])
        }

        cases.forEach { case ->
            val outcome = undo.perform(case.id)
            assertTrue("${case.id} should revert: ${outcome.message}", outcome.result.ok)
            assertTrue(outcome.result.reverted)
            assertEquals(
                "${case.id} did not restore its old value",
                case.old,
                settings.values[case.key],
            )
            val message = requireNotNull(outcome.message)
            assertTrue("$case.id message was '$message'", message.contains("Valeurs remises"))
            assertTrue("$case.id message was '$message'", message.contains("${case.key}=${case.old}"))
        }
        assertTrue(engine.journal.isEmpty())
    }
}
