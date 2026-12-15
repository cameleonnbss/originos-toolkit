package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AboutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutInfoTest {

    @Test
    fun releaseNotesPointAtTheInstalledTagNotLatest() {
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.30.0",
            AboutInfo.releaseNotesUrl("1.30.0"),
        )
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.30.0",
            AboutInfo.releaseNotesUrl("v1.30.0"),
        )
    }

    @Test
    fun buildConfigCarriesTheVersionCodeAndBuildDate() {
        assertEquals("1.30.1", BuildConfig.VERSION_NAME)
        assertEquals(44, BuildConfig.VERSION_CODE)
        assertTrue(BuildConfig.BUILD_DATE.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
