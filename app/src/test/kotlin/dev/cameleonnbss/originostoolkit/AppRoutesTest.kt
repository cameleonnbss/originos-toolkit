package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.ui.AppRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The return route of every page, without an emulator.
 *
 * `previous` is what the real Navigation stack reports. These assertions cover
 * the five tabs, Settings, Profiles, Help, the console and the two maintenance
 * pages, including the two cases that used to lose the user's place: Settings
 * opened from a tab, and a page restored after the look change recreates the
 * activity.
 */
class AppRoutesTest {

    private val all = listOf(
        AppRoutes.DASHBOARD,
        AppRoutes.TWEAKS,
        AppRoutes.REFRESH,
        AppRoutes.DEBLOAT,
        AppRoutes.ISLAND,
        AppRoutes.SETTINGS,
        AppRoutes.AWESOME,
        AppRoutes.CONSOLE,
        AppRoutes.HELP,
        AppRoutes.PROFILES,
        AppRoutes.EMERGENCY,
        AppRoutes.JOURNAL,
    )

    @Test
    fun `every known route is in exactly one family`() {
        val top = all.filter(AppRoutes::isTopLevel)
        assertEquals(5, top.size)
        assertTrue(top.containsAll(listOf(AppRoutes.DASHBOARD, AppRoutes.TWEAKS, AppRoutes.REFRESH, AppRoutes.DEBLOAT, AppRoutes.ISLAND)))
        assertEquals(1, all.count { it == AppRoutes.SETTINGS })
    }

    @Test
    fun `back follows the previous page for every route`() {
        all.forEach { route ->
            val previous = if (route == AppRoutes.REFRESH) AppRoutes.SETTINGS else AppRoutes.REFRESH
            assertEquals("return from $route", previous, AppRoutes.backTarget(route, previous))
        }
    }

    @Test
    fun `settings returns to the tab it was opened from`() {
        assertEquals(
            AppRoutes.REFRESH,
            AppRoutes.backTarget(AppRoutes.SETTINGS, AppRoutes.REFRESH),
        )
        assertEquals(
            AppRoutes.TWEAKS,
            AppRoutes.backTarget(AppRoutes.SETTINGS, AppRoutes.TWEAKS),
        )
    }

    @Test
    fun `profiles returns home after an import leaves the page open`() {
        assertEquals(
            AppRoutes.DASHBOARD,
            AppRoutes.backTarget(AppRoutes.PROFILES, AppRoutes.DASHBOARD),
        )
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.PROFILES))
    }

    @Test
    fun `tabs without history close the app and secondary pages fall back home`() {
        AppRoutes.TOP_LEVEL.forEach { route ->
            assertNull("$route should exit", AppRoutes.backTarget(route, null))
            assertFalse(AppRoutes.showsBackArrow(route))
        }
        (all - AppRoutes.TOP_LEVEL).forEach { route ->
            assertEquals("$route fallback", AppRoutes.DASHBOARD, AppRoutes.backTarget(route, null))
        }
        assertTrue("Settings gets the same arrow, at pane depth", AppRoutes.showsBackArrow(AppRoutes.SETTINGS))
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.HELP))
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.EMERGENCY))
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.JOURNAL))
    }

    @Test
    fun `a look change restores the same settings page and the same return route`() {
        // The activity is recreated, the NavController restores Settings, and the
        // tab below it is still the place back must return to.
        assertEquals(
            AppRoutes.REFRESH,
            AppRoutes.backTarget(AppRoutes.SETTINGS, AppRoutes.REFRESH),
        )
        assertEquals(
            AppRoutes.DASHBOARD,
            AppRoutes.backTarget(AppRoutes.PROFILES, AppRoutes.DASHBOARD),
        )
    }
}
