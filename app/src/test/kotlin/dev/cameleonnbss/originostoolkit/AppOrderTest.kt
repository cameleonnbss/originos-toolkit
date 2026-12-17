package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.AppOrder
import org.junit.Assert.assertEquals
import org.junit.Test

/** The app lists are ordered by what a person sees, not by package id. */
class AppOrderTest {

    @Test
    fun packagesSortByTheirVisibleLabel() {
        val packages = listOf(
            "com.vivo.gamewatch",
            "com.android.settings",
            "com.vivo.browser",
            "com.google.android.youtube",
        )
        val labels = mapOf(
            "com.vivo.gamewatch" to "Game Assistant",
            "com.android.settings" to "Settings",
            "com.vivo.browser" to "vivo Browser",
        )
        // The browser and YouTube have no label: their package id is the row
        // title, so they sort by it. Case does not matter.
        assertEquals(
            listOf(
                "com.google.android.youtube",
                "com.vivo.gamewatch",
                "com.android.settings",
                "com.vivo.browser",
            ),
            AppOrder.byLabel(packages, labels),
        )
    }

    @Test
    fun aBlankOrIdenticalLabelFallsBackToThePackageId() {
        val packages = listOf("com.zeta.app", "com.alpha.app", "com.beta.app")
        val labels = mapOf(
            "com.zeta.app" to "   ",
            "com.alpha.app" to "com.alpha.app",
            "com.beta.app" to "Beta",
        )
        assertEquals(
            listOf("com.beta.app", "com.alpha.app", "com.zeta.app"),
            AppOrder.byLabel(packages, labels),
        )
    }

    @Test
    fun refreshAppsPutsPinnedAppsFirstThenSortsByLabel() {
        val apps = listOf(
            AppEntry("com.b.app", "Bravo"),
            AppEntry("com.a.app", "alpha"),
            AppEntry("com.c.app", "Charlie"),
            AppEntry("com.d.app", "Delta"),
        )
        val ordered = AppOrder.refreshApps(apps, query = "", pinned = setOf("com.d.app", "com.b.app"))
        assertEquals(
            listOf("com.b.app", "com.d.app", "com.a.app", "com.c.app"),
            ordered.map { it.packageName },
        )
    }

    @Test
    fun refreshAppsSearchesLabelAndPackageAndTrimsTheQuery() {
        val apps = listOf(
            AppEntry("com.vivo.gamewatch", "Game Assistant"),
            AppEntry("com.android.settings", "Settings"),
            AppEntry("com.blank.label", ""),
        )
        assertEquals(
            listOf("com.vivo.gamewatch"),
            AppOrder.refreshApps(apps, "  assistant ", emptySet()).map { it.packageName },
        )
        assertEquals(
            listOf("com.android.settings"),
            AppOrder.refreshApps(apps, "android.settings", emptySet()).map { it.packageName },
        )
        assertEquals(
            listOf("com.blank.label"),
            AppOrder.refreshApps(apps, "blank.label", emptySet()).map { it.packageName },
        )
        assertEquals(3, AppOrder.refreshApps(apps, "", emptySet()).size)
    }
    @Test
    fun refreshAppsIgnoresAccentsAndCase() {
        val apps = listOf(
            AppEntry("com.example.settings", "Réglages"),
            AppEntry("com.example.screen", "Écran"),
            AppEntry("com.example.clock", "Horloge"),
        )
        assertEquals(
            listOf("com.example.settings"),
            AppOrder.refreshApps(apps, "reglages", emptySet()).map { it.packageName },
        )
        assertEquals(
            listOf("com.example.screen"),
            AppOrder.refreshApps(apps, "  ECRAN ", emptySet()).map { it.packageName },
        )
    }

}
