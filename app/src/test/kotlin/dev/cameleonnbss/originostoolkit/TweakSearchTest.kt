package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.TweakSearch
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TweakSearchTest {

    private fun tweak(id: String, name: String, summary: String, details: String = "") = Tweak(
        id = id,
        name = name,
        category = "display",
        summary = summary,
        details = details,
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = emptyList(),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val refresh = tweak(
        "force-max-refresh-rate",
        "Fréquence maximale",
        "Réseau et réglages système.",
        "Écrit la fréquence et le débit réseau.",
    )
    private val network = tweak(
        "wifi-scan",
        "Analyse Wi-Fi",
        "Coupe la recherche en arrière-plan.",
    )
    private val all = listOf(refresh, network)

    @Test
    fun `an accent-less query finds an accented name`() {
        assertEquals(listOf(refresh), TweakSearch.filter(all, "frequence"))
        assertEquals(listOf(refresh), TweakSearch.filter(all, "FREQUENCE"))
    }

    @Test
    fun `an accent-less query finds an accented summary`() {
        assertEquals(listOf(refresh), TweakSearch.filter(all, "reseau"))
    }

    @Test
    fun `details are searched too`() {
        assertEquals(listOf(refresh), TweakSearch.filter(all, "debit"))
    }

    @Test
    fun `an id is matched without accents`() {
        assertEquals(listOf(network), TweakSearch.filter(all, "wifi-SCAN"))
    }

    @Test
    fun `a blank query keeps every tweak`() {
        assertEquals(all, TweakSearch.filter(all, "  "))
    }

    @Test
    fun `a missing word returns nothing`() {
        assertTrue(TweakSearch.filter(all, "zzz").isEmpty())
        assertFalse(TweakSearch.matches(refresh, "bluetooth"))
    }
}
