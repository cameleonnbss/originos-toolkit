package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.TweakFilter
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Search, the three filters, and the favorites-first order are one pure query. */
class TweaksFilterTest {

    private fun tweak(
        id: String,
        name: String,
        summary: String,
        settings: Boolean,
    ) = Tweak(
        id = id,
        name = name,
        category = "test",
        summary = summary,
        details = "",
        risk = Risk.LOW,
        requires = if (settings) Requirement.SETTINGS else Requirement.SHIZUKU,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            if (settings) {
                Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24"))
            } else {
                Action("pm_disable", mapOf("pkg" to "com.example.$id"))
            },
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val display = tweak("display", "Fréquence d’affichage", "Règle la fréquence réseau.", settings = true)
    private val battery = tweak("battery", "Batterie", "Réduit la recherche en arrière-plan.", settings = true)
    private val debloat = tweak("debloat", "Navigateur", "Désactive une application système.", settings = false)

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = listOf(Category("test", "Test", "", "")),
        tweaks = listOf(display, battery, debloat),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private fun state(
        favorites: Set<String> = emptySet(),
        applied: List<String> = emptyList(),
    ) = ToolkitUiState(
        catalog = catalog,
        favorites = favorites,
        journal = applied.map {
            JournalEntry(it, it, "", listOf(Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "12"))))
        },
    )

    @Test
    fun `the no shizuku filter keeps only settings tweaks`() {
        assertEquals(
            listOf(display, battery),
            state().filteredTweaks(null, "", TweakFilter.NO_SHIZUKU),
        )
    }

    @Test
    fun `the favorites filter keeps only starred tweaks`() {
        assertEquals(
            listOf(battery),
            state(favorites = setOf("battery")).filteredTweaks(null, "", TweakFilter.FAVORITES),
        )
        assertTrue(state().filteredTweaks(null, "", TweakFilter.FAVORITES).isEmpty())
    }

    @Test
    fun `the applied filter reads the journal`() {
        assertEquals(
            listOf(debloat),
            state(applied = listOf("debloat")).filteredTweaks(null, "", TweakFilter.APPLIED),
        )
    }

    @Test
    fun `favorites sort to the top and keep catalog order inside each group`() {
        assertEquals(
            listOf(battery, display, debloat),
            state(favorites = setOf("battery")).filteredTweaks(null, "", null),
        )
    }

    @Test
    fun `search still finds an accent-less description inside a filter`() {
        assertEquals(
            listOf(battery),
            state(favorites = setOf("battery")).filteredTweaks(null, "recherche", TweakFilter.FAVORITES),
        )
    }

    @Test
    fun `a filter with no match returns an empty list, not the whole catalog`() {
        assertTrue(
            state(favorites = emptySet())
                .filteredTweaks(null, "", TweakFilter.FAVORITES)
                .isEmpty(),
        )
    }
}
