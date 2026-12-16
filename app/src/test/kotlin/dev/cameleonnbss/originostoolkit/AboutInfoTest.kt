package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AboutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutInfoTest {

    @Test
    fun releaseNotesPointAtTheInstalledTagNotLatest() {
        val version = BuildConfig.VERSION_NAME
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v$version",
            AboutInfo.releaseNotesUrl(version),
        )
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v$version",
            AboutInfo.releaseNotesUrl("v$version"),
        )
    }

    @Test
    fun buildConfigCarriesTheVersionCodeAndBuildDate() {
        assertEquals("1.30.4", BuildConfig.VERSION_NAME)
        assertEquals(47, BuildConfig.VERSION_CODE)
        assertTrue(BuildConfig.BUILD_DATE.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
