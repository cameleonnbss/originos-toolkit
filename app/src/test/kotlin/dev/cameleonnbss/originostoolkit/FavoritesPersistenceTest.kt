package dev.cameleonnbss.originostoolkit

import android.content.Context
import dev.cameleonnbss.originostoolkit.core.Prefs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A new Prefs object is what the app gets on the next launch. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-rFR-w400dp")
class FavoritesPersistenceTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Before
    @After
    fun clear() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `favorites survive a new app launch`() {
        Prefs(context).favoriteTweaks = setOf("show-touches", "clock-24-hour")

        // A second instance reads the same on-disk preference file.
        assertEquals(
            setOf("show-touches", "clock-24-hour"),
            Prefs(context).favoriteTweaks,
        )
    }

    @Test
    fun `removing the last favorite leaves an empty set`() {
        val prefs = Prefs(context)
        prefs.favoriteTweaks = setOf("show-touches")
        prefs.favoriteTweaks = prefs.favoriteTweaks - "show-touches"

        assertEquals(emptySet<String>(), Prefs(context).favoriteTweaks)
    }
}
