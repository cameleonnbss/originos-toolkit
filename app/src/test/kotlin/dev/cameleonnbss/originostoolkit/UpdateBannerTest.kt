package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.UpdateBanner
import dev.cameleonnbss.originostoolkit.core.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateBannerTest {

    @Test
    fun anInstalledBuildAtTheLatestVersionHasNoBanner() {
        assertNull(
            UpdateBanner.from(
                UpdateChecker.Outcome.Available("1.28.0", "https://example.test/128"),
                "1.28.0",
            ),
        )
        assertNull(UpdateBanner.from(UpdateChecker.Outcome.UpToDate, "1.28.0"))
    }

    @Test
    fun aNewerReleaseAndOnlyANewerReleaseShowsTheBanner() {
        val banner = UpdateBanner.from(
            UpdateChecker.Outcome.Available("1.29.0", "https://example.test/129"),
            "1.28.0",
        )
        assertEquals("1.29.0", banner?.version)
        assertEquals("https://example.test/129", banner?.url)
        assertNull(UpdateBanner.from(UpdateChecker.Outcome.NoNetwork, "1.28.0"))
        assertNull(UpdateBanner.from(UpdateChecker.Outcome.Failed, "1.28.0"))
    }
}
