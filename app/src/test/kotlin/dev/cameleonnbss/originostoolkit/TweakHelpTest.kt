package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.ui.AppRoutes
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import dev.cameleonnbss.originostoolkit.ui.help.RevertKind
import dev.cameleonnbss.originostoolkit.ui.help.TweakHelp
import dev.cameleonnbss.originostoolkit.ui.help.TweakHelpSection
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The help page is built from the real catalog, so these tests read the same
 * JSON the app ships. A new tweak without a section, or a dangerous tweak
 * without a localized warning, fails `./gradlew test` before release.
 */
class TweakHelpTest {

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir")) {
            "originos.catalog.dir must be set by the build (see app/build.gradle.kts)"
        }
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = JSONObject(File(dir, "awesome.json").readText()),
        )
    }

    private val sections: List<TweakHelpSection> = TweakHelp.sections(catalog)

    @Test
    fun `every catalog tweak has exactly one help section`() {
        assertEquals(catalog.tweaks.size, sections.size)
        assertEquals(catalog.tweaks.map { it.id }, sections.map { it.tweak.id })
        assertEquals(sections.size, sections.map { it.tweak.id }.distinct().size)
    }

    @Test
    fun `every section names what changes and a risk`() {
        sections.forEach { section ->
            val tweak = section.tweak
            assertTrue("${tweak.id}: empty summary", tweak.summary.isNotBlank())
            assertTrue("${tweak.id}: empty details", tweak.details.isNotBlank())
            assertTrue("${tweak.id}: empty risk", tweak.risk.id.isNotBlank())
        }
    }

    @Test
    fun `every section has a real way back`() {
        sections.forEach { section ->
            when (section.kind) {
                RevertKind.NO_UNDO -> assertTrue(
                    "${section.tweak.id}: no undo but marked reversible",
                    !section.tweak.reversible,
                )
                RevertKind.EXPLICIT -> {
                    assertTrue("${section.tweak.id}: explicit revert is empty", section.revertCommands.isNotEmpty())
                    section.revertCommands.forEach { command ->
                        assertTrue("${section.tweak.id}: blank revert command", command.isNotBlank())
                    }
                }
                RevertKind.DERIVED -> {
                    assertTrue("${section.tweak.id}: derived revert is not reversible", section.tweak.reversible)
                    assertTrue("${section.tweak.id}: derived revert has commands", section.revertCommands.isEmpty())
                }
            }
        }
    }

    @Test
    fun `a one shot with an off command still shows that command`() {
        val section = sections.first { it.tweak.id == "fixed-performance-mode" }
        assertEquals(RevertKind.NO_UNDO, section.kind)
        assertTrue(
            "the catalog's off command is missing from help",
            section.revertCommands.any { it.contains("set-fixed-performance-mode-enabled false") },
        )
    }

    @Test
    fun `one shot tweaks are no undo`() {
        val oneShots = catalog.tweaks.filter { !it.reversible }
        assertTrue("expected at least one one-shot tweak", oneShots.isNotEmpty())
        oneShots.forEach { tweak ->
            val section = sections.first { it.tweak.id == tweak.id }
            assertEquals("${tweak.id}: one-shot is not NO_UNDO", RevertKind.NO_UNDO, section.kind)
        }
    }

    @Test
    fun `explicit revert commands are shown for every explicit tweak`() {
        val explicit = sections.filter { it.kind == RevertKind.EXPLICIT }
        assertTrue("expected explicit reverts in the catalog", explicit.isNotEmpty())
        explicit.forEach { section ->
            assertTrue(
                "${section.tweak.id}: catalog names a revert but no command was rendered",
                section.revertCommands.isNotEmpty(),
            )
        }
    }

    @Test
    fun `index is unique and follows catalog order`() {
        sections.forEachIndexed { index, section ->
            assertEquals(section.tweak.id, index, TweakHelp.indexOf(sections, section.tweak.id))
        }
        assertEquals(-1, TweakHelp.indexOf(sections, "not-a-tweak"))
    }

    @Test
    fun `a tweak link aims at help and back still knows the page`() {
        assertEquals("help", AppRoutes.helpRoute(null))
        assertEquals("help", AppRoutes.helpRoute("  "))
        val route = AppRoutes.helpRoute("density-compact")
        assertEquals("help?tweak=density-compact", route)
        assertEquals("help", AppRoutes.baseRoute(route))
        assertEquals("help", AppRoutes.baseRoute(AppRoutes.HELP))
        assertTrue(AppRoutes.showsBackArrow(route))
    }

    @Test
    fun `every danger notice has a localized warning and recovery`() {
        val dangerous = catalog.tweaks.filter { it.danger != null }
        assertTrue("expected dangerous tweaks in the catalog", dangerous.isNotEmpty())
        dangerous.forEach { tweak ->
            assertNotNull(
                "${tweak.id}: help section is missing",
                sections.firstOrNull { it.tweak.id == tweak.id },
            )
            assertNotNull(
                "${tweak.id}: no French/English warning resource",
                DangerCopy.warningRes(tweak.id),
            )
            assertNotNull(
                "${tweak.id}: no French/English recovery resource",
                DangerCopy.recoveryRes(tweak.id),
            )
        }
    }
}
