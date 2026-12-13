package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which tweaks must stop and ask.
 *
 * The screen asks for a danger notice, and also for any one-shot that has no
 * revert. These tests hold the catalogue to the same rule, so a new risky entry
 * cannot slip through with an empty dialog.
 */
class DangerConfirmationTest {

    private val catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = null,
        )
    }

    @Test
    fun `every high risk or irreversible tweak asks first`() {
        val offenders = catalog.tweaks.filter { tweak ->
            (tweak.risk == Risk.HIGH || !tweak.reversible) &&
                !DangerCopy.requiresConfirmation(tweak)
        }
        assertTrue("these must ask before applying: ${offenders.map { it.id }}", offenders.isEmpty())
    }

    @Test
    fun `every guarded tweak carries a warning and a way back`() {
        catalog.tweaks.filter(DangerCopy::requiresConfirmation).forEach { tweak ->
            assertNotNull("${tweak.id} has no warning", DangerCopy.warningRes(tweak.id))
            assertNotNull("${tweak.id} has no recovery", DangerCopy.recoveryRes(tweak.id))
            val danger = tweak.danger
            assertNotNull("${tweak.id} needs a catalogue notice", danger)
            assertTrue(danger!!.warning.isNotBlank())
            assertTrue(danger.recovery.isNotBlank())
        }
    }

    @Test
    fun `a safe reversible tweak still applies without a dialog`() {
        val safe = catalog.tweak("force-max-refresh-rate")
        assertNotNull(safe)
        assertTrue(!DangerCopy.requiresConfirmation(requireNotNull(safe)))
    }
}
