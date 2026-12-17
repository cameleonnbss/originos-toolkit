package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.AboutFactsReader
import dev.cameleonnbss.originostoolkit.core.AboutInfo
import org.junit.Assert.assertNull
import java.io.File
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
    fun fingerprintsUseUppercaseBytesSeparatedByColonsAndWrapCleanly() {
        val digest = byteArrayOf(0xDB.toByte(), 0xD2.toByte(), 0x98.toByte(), 0xE8.toByte())
        assertEquals("DB:D2:98:E8", AboutInfo.formatFingerprint(digest))

        val full = "DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:" +
            "94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D"
        val lines = AboutInfo.fingerprintLines(full).lines()
        assertEquals(4, lines.size)
        lines.forEach { assertEquals("8 bytes per line: $it", 8, it.split(':').size) }
        assertEquals(full, lines.joinToString(":"))
    }

    @Test
    fun sha256IsLowercaseHexAndWrapsIntoFourLines() {
        val sha = "68163209c76de8ea221d0b11267540c39eef009266fc9272c0722bf9891882c5"
        val lines = AboutInfo.sha256Lines(sha).lines()
        assertEquals(4, lines.size)
        lines.forEach { assertEquals(16, it.length) }
        assertEquals(sha, lines.joinToString(""))
    }

    @Test
    fun sha256OfAFileMatchesTheKnownDigestOfAbc() {
        val file = File.createTempFile("about-sha", ".bin")
        try {
            file.writeBytes("abc".toByteArray(Charsets.UTF_8))
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                AboutFactsReader.sha256Of(file),
            )
            assertNull(AboutFactsReader.sha256Of(File(file.parentFile, "does-not-exist.bin")))
        } finally {
            file.delete()
        }
    }

    @Test
    fun buildConfigCarriesTheVersionCodeAndBuildDate() {
        assertEquals("1.31.0", BuildConfig.VERSION_NAME)
        assertEquals(53, BuildConfig.VERSION_CODE)
        assertTrue(BuildConfig.BUILD_DATE.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }
}
