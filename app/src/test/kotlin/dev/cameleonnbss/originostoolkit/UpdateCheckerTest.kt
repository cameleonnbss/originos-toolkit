package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.UpdateChecker
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `a later patch is newer`() {
        assertTrue(UpdateChecker.isNewer("1.14.0", "1.15.0"))
        assertTrue(UpdateChecker.isNewer("1.15.0", "1.15.1"))
    }

    @Test
    fun `minor numbers compare as numbers, not as text`() {
        assertTrue(UpdateChecker.isNewer("1.9.0", "1.10.0"))
        assertFalse(UpdateChecker.isNewer("1.10.0", "1.9.0"))
    }

    @Test
    fun `the v prefix is ignored`() {
        assertTrue(UpdateChecker.isNewer("1.14.0", "v1.15.0"))
        assertEquals(0, UpdateChecker.compare("v1.15.0", "1.15.0"))
    }

    @Test
    fun `the same version is not newer`() {
        assertFalse(UpdateChecker.isNewer("1.15.0", "1.15.0"))
        assertEquals(0, UpdateChecker.compare("1.15.0", "1.15.0"))
    }

    @Test
    fun `an older version is not newer`() {
        assertFalse(UpdateChecker.isNewer("1.15.0", "1.14.0"))
    }

    @Test
    fun `a release beats its prerelease`() {
        assertTrue(UpdateChecker.isNewer("1.15.0-beta.1", "1.15.0"))
        assertFalse(UpdateChecker.isNewer("1.15.0", "1.15.0-beta.1"))
    }

    @Test
    fun `missing segments count as zero`() {
        assertEquals(0, UpdateChecker.compare("1.15", "1.15.0"))
        assertTrue(UpdateChecker.isNewer("1.15", "1.15.1"))
    }

    @Test
    fun `the release parser reads the tag and the page`() {
        val release = UpdateChecker.parseRelease(
            """{"tag_name":"v1.15.0","html_url":"https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.15.0"}""",
        )
        assertEquals("1.15.0", release?.version)
        assertEquals(
            "https://github.com/cameleonnbss/originos-toolkit/releases/tag/v1.15.0",
            release?.url,
        )
    }

    @Test
    fun `the release parser falls back to the releases page`() {
        val release = UpdateChecker.parseRelease("""{"tag_name":"v1.15.0"}""")
        assertEquals(UpdateChecker.RELEASES_URL, release?.url)
    }

    @Test
    fun `a body without a tag is not a release`() {
        assertNull(UpdateChecker.parseRelease("""{"html_url":"https://example.test"}"""))
        assertNull(UpdateChecker.parseRelease("not json"))
    }

    @Test
    fun `an offline phone gets its own outcome`() = runBlocking {
        val outcome = UpdateChecker.check("1.26.0") { throw IOException("offline") }
        assertTrue(outcome is UpdateChecker.Outcome.NoNetwork)
    }
}
