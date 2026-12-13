package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.JournalStore
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall
import dev.cameleonnbss.originostoolkit.core.shell.RunnerProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.core.shell.ShellResult
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Says no to every command, like a phone with no Shizuku and no settings grant. */
private class RefusingShell : ShellRunner {
    override val label = "no access"
    override val level = AccessLevel.NONE
    override val canWrite = false

    override fun isAvailable() = true

    override fun exec(call: ShellCall): ShellResult =
        ShellResult(call.render(), stderr = "Permission denied", code = 127)
}

private class NoAccessProvider : RunnerProvider {
    override val active: ShellRunner = RefusingShell()
    override val state: ShizukuState = ShizukuState()
}

private class MemoryJournal : JournalStore {
    private var entries: List<JournalEntry> = emptyList()
    override fun load(): List<JournalEntry> = entries
    override fun save(entries: List<JournalEntry>) {
        this.entries = entries
    }
}

/**
 * The no-Shizuku walkthrough, at the layer under the UI.
 *
 * Every tweak is planned and status-checked; every tweak that needs access is
 * applied and must come back as a refusal with a reason. A thrown exception
 * fails the test, because the screen would have shown a crash instead of a
 * sentence.
 */
class NoShizukuWalkthroughTest {

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = null,
        )
    }

    @Test
    fun `every tweak previews without access`() {
        val engine = TweakEngine(NoAccessProvider(), MemoryJournal())
        catalog.tweaks.forEach { tweak ->
            // A preview reads nothing from the device; it must work in any state.
            engine.plan(tweak)
        }
        assertTrue(catalog.tweaks.isNotEmpty())
    }

    @Test
    fun `every status check survives no access`() {
        val engine = TweakEngine(NoAccessProvider(), MemoryJournal())
        catalog.tweaks.forEach { tweak -> engine.status(tweak) }
    }

    @Test
    fun `every tweak that needs access refuses with a reason`() {
        val engine = TweakEngine(NoAccessProvider(), MemoryJournal())
        var checked = 0
        catalog.tweaks.forEach { tweak ->
            val required = Access.of(tweak)
            if (required == AccessLevel.NONE) return@forEach
            val result = engine.apply(tweak)
            checked++
            assertTrue(
                "${tweak.id} should refuse without access",
                result.errors.isNotEmpty(),
            )
            assertTrue(
                "${tweak.id} should name the missing access: ${result.errors}",
                result.errors.any { it.contains("needs") },
            )
        }
        assertTrue("expected some tweaks to need access", checked > 0)
    }

    @Test
    fun `a profile is not reported as fully applied without access`() {
        val engine = TweakEngine(NoAccessProvider(), MemoryJournal())
        val profile = catalog.profiles.firstOrNull { candidate ->
            catalog.resolve(listOf(candidate.id)).isNotEmpty()
        }
        assertTrue("the catalog should carry a usable profile", profile != null)
        val tweaks = catalog.resolve(listOf(profile!!.id))
        assertTrue(tweaks.isNotEmpty())
        val results = tweaks.map { engine.apply(it) }
        // With no shell and no settings grant, at least one step must refuse.
        // applyIds counts these; the old code showed the profile as applied.
        assertTrue(results.any { it.errors.isNotEmpty() })
        assertFalse(results.all { it.ok })
    }
}
