package dev.cameleonnbss.originostoolkit

import android.content.Context
import dev.cameleonnbss.originostoolkit.core.Prefs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The history is useful only if it keeps five distinct queries and persists. */
@RunWith(RobolectricTestRunner::class)
class SearchHistoryTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    @After
    fun clear() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun keepsTheFiveNewestDistinctSearches() {
        val prefs = Prefs(context)
        listOf("one", "two", "three", "four", "five", "six").forEach(prefs::recordSearch)

        assertEquals(
            listOf("six", "five", "four", "three", "two"),
            prefs.recentSearches(),
        )

        prefs.recordSearch("four")
        assertEquals(
            listOf("four", "six", "five", "three", "two"),
            prefs.recentSearches(),
        )
    }

    @Test
    fun survivesANewPrefsInstanceAndCanBeCleared() {
        Prefs(context).apply {
            recordSearch("refresh")
            recordSearch("  ")
        }

        val reopened = Prefs(context)
        assertEquals(listOf("refresh"), reopened.recentSearches())
        reopened.clearRecentSearches()
        assertTrue(reopened.recentSearches().isEmpty())
    }
}
