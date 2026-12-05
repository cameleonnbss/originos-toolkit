package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.FpsSampler
import dev.cameleonnbss.originostoolkit.core.IslandRecast
import dev.cameleonnbss.originostoolkit.core.OriginIsland.OriginIslandTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** The recast rules: progress overrides, title fallback, text cleaning. */
class IslandRecastTest {

    @Test
    fun `a live progress bar forces the progress template`() {
        val decision = IslandRecast.decide(OriginIslandTemplate.CAPSULE, 40, 100)
        assertEquals(OriginIslandTemplate.PROGRESS, decision.template)
        assertEquals(40, decision.progress)
        assertEquals(100, decision.progressMax)
        assertFalse(decision.skip)
    }

    @Test
    fun `an app without progress keeps its configured template`() {
        val decision = IslandRecast.decide(OriginIslandTemplate.TEXT_ICON, 0, 0)
        assertEquals(OriginIslandTemplate.TEXT_ICON, decision.template)
        assertEquals(0, decision.progress)
        assertEquals(0, decision.progressMax)
    }

    @Test
    fun `finished and not-started progress do not count as live`() {
        // 0/max and max/max are not running bars; keep the configured template.
        assertEquals(
            OriginIslandTemplate.RHYTHM,
            IslandRecast.decide(OriginIslandTemplate.RHYTHM, 0, 100).template,
        )
        assertEquals(
            OriginIslandTemplate.RHYTHM,
            IslandRecast.decide(OriginIslandTemplate.RHYTHM, 100, 100).template,
        )
    }

    @Test
    fun `display title prefers the friendly label`() {
        assertEquals("Spotify", IslandRecast.displayTitle("Spotify", "com.spotify.music"))
        assertEquals("com.unknown.app", IslandRecast.displayTitle(null, "com.unknown.app"))
        assertEquals("com.blank.app", IslandRecast.displayTitle("  ", "com.blank.app"))
    }

    @Test
    fun `text cleaning flattens spans and drops blanks`() {
        assertEquals("Playing", IslandRecast.cleanText("  Playing "))
        assertNull(IslandRecast.cleanText("   "))
        assertNull(IslandRecast.cleanText(null))
    }

    @Test
    fun `media and navigation apps land in their buckets`() {
        assertEquals(IslandRecast.AppKind.MUSIC, IslandRecast.kindFor("Spotify", "com.spotify.music"))
        assertEquals(IslandRecast.AppKind.MUSIC, IslandRecast.kindFor(null, "com.deezer.android.app"))
        assertEquals(
            IslandRecast.AppKind.NAVIGATION,
            IslandRecast.kindFor("Maps", "com.google.android.apps.maps"),
        )
        assertEquals(IslandRecast.AppKind.NAVIGATION, IslandRecast.kindFor("Waze", "com.waze"))
        assertEquals(IslandRecast.AppKind.OTHER, IslandRecast.kindFor("Messages", "com.android.messaging"))
    }

    @Test
    fun `the window-manager fallback reads focused windows`() {
        // A build that summarises `activity activities` away still prints the
        // window manager's focus line; the fallback must read it.
        assertEquals(
            "com.example.browser",
            FpsSampler.foregroundPackageFromWindow(
                "  mCurrentFocus=Window{a1b2c3 u0 com.example.browser/com.example.BrowserActivity}",
            ),
        )
        assertNull(FpsSampler.foregroundPackageFromWindow("no focus lines here"))
    }

    @Test
    fun `the fallback skips launchers`() {
        assertEquals(
            "com.example.app",
            FpsSampler.foregroundPackageFromWindow(
                "mCurrentFocus=Window{a1b2 u0 com.google.android.apps.nexuslauncher/com.google.android.apps.nexuslauncher.NexusLauncherActivity}\n" +
                    "mFocusedApp=ActivityRecord{c3d4 u0 com.example.app/.MainActivity}",
            ),
        )
    }

    // -- enabled notification listeners ---------------------------------------
    //
    // The setting is a colon-separated list. Reading only the first entry was a
    // real bug: with any other listener already enabled, the app reported the
    // grant as missing right after the user had given it.

    @Test
    fun `a listener listed first is detected`() {
        assertEquals(
            true,
            IslandRecast.listenerEnabled(
                "com.example.mine/com.example.mine.Svc",
                "com.example.mine",
            ),
        )
    }

    @Test
    fun `a listener listed after another one is detected`() {
        assertEquals(
            true,
            IslandRecast.listenerEnabled(
                "com.other.one/com.other.one.Svc:com.example.mine/com.example.mine.Svc",
                "com.example.mine",
            ),
        )
    }

    @Test
    fun `a listener in the middle of a long list is detected`() {
        assertEquals(
            true,
            IslandRecast.listenerEnabled(
                "a/a.A:b/b.B:com.example.mine/com.example.mine.Svc:c/c.C",
                "com.example.mine",
            ),
        )
    }

    @Test
    fun `another apps listener does not count as ours`() {
        assertEquals(
            false,
            IslandRecast.listenerEnabled(
                "com.other.one/com.other.one.Svc",
                "com.example.mine",
            ),
        )
    }

    @Test
    fun `a package-name prefix is not a match`() {
        // substringBefore("/") must be compared whole, not by prefix.
        assertEquals(
            false,
            IslandRecast.listenerEnabled(
                "com.example.mine.extra/com.example.mine.extra.Svc",
                "com.example.mine",
            ),
        )
    }

    @Test
    fun `a bare package name with no class is not a listener`() {
        assertEquals(
            false,
            IslandRecast.listenerEnabled("com.example.mine", "com.example.mine"),
        )
    }

    @Test
    fun `empty and missing settings mean not granted`() {
        assertEquals(false, IslandRecast.listenerEnabled(null, "com.example.mine"))
        assertEquals(false, IslandRecast.listenerEnabled("", "com.example.mine"))
        assertEquals(false, IslandRecast.listenerEnabled("  ", "com.example.mine"))
    }
}
