package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AboutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutInfoTest {

    @Test
    fun releaseNotesPointAtTheInstalledTagNotLatest() {
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.28.0",
            AboutInfo.releaseNotesUrl("1.28.0"),
        )
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.28.0",
            AboutInfo.releaseNotesUrl("v1.28.0"),
        )
    }

    @Test
    fun buildConfigCarriesTheVersionCodeAndBuildDate() {
        assertEquals("1.28.0", BuildConfig.VERSION_NAME)
        assertEquals(41, BuildConfig.VERSION_CODE)
        assertTrue(BuildConfig.BUILD_DATE.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
