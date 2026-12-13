package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.ProfileFile
import dev.cameleonnbss.originostoolkit.core.ProfileFileCodec
import dev.cameleonnbss.originostoolkit.core.ProfileSkipReason
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Profile as CatalogProfile
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileFileTest {

    private fun tweak(id: String, name: String, requires: Requirement = Requirement.SETTINGS) = Tweak(
        id = id,
        name = name,
        category = "display",
        summary = "",
        details = "",
        risk = Risk.LOW,
        requires = requires,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = emptyList(),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val settings = tweak("force-max-refresh-rate", "Force maximum refresh rate")
    private val shell = tweak("wifi-scan", "Wi-Fi scan", Requirement.SHIZUKU)
    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = emptyList(),
        tweaks = listOf(settings, shell),
        profiles = listOf(
            CatalogProfile("gaming", "Gaming", "A short bundle.", "gamepad", listOf(settings.id, shell.id)),
        ),
        awesome = emptyList(),
    )

    @Test
    fun `a real file is written, read back, and reports the blocked tweak`() {
        val profile = catalog.profiles.first()
        val exported = ProfileFileCodec.build(profile, catalog) { it.id == settings.id }
        val file = File.createTempFile("originos-profile-", ".json")
        try {
            file.writeText(ProfileFileCodec.encode(exported))
            val raw = file.readText()
            val decoded = ProfileFileCodec.decode(raw)
            assertTrue("the file must parse", decoded is ProfileFileCodec.Result.Ok)
            val parsed = (decoded as ProfileFileCodec.Result.Ok).profile
            assertEquals("Gaming", parsed.name)
            assertEquals(listOf(settings.id, shell.id), parsed.tweakIds)
            assertEquals(1, parsed.skipped.size)
            assertEquals(ProfileSkipReason.NEEDS_ACCESS, parsed.skipped.single().reason)

            val import = ProfileFileCodec.resolve(parsed, catalog) { it.id == settings.id }
            assertEquals(listOf(settings.id), import.accepted.map { it.id })
            assertEquals(listOf(shell.id), import.skipped.map { it.id })
            assertEquals(ProfileSkipReason.NEEDS_ACCESS, import.skipped.single().reason)
        } finally {
            file.delete()
        }
    }

    @Test
    fun `an unknown tweak is ignored, not dropped silently`() {
        val exported = ProfileFile(
            name = "Gaming",
            profileId = "gaming",
            tweakIds = listOf(settings.id, "removed-in-a-later-catalog"),
        )
        val parsed = (ProfileFileCodec.decode(ProfileFileCodec.encode(exported)) as ProfileFileCodec.Result.Ok).profile
        val import = ProfileFileCodec.resolve(parsed, catalog) { true }
        assertEquals(listOf(settings.id), import.accepted.map { it.id })
        assertEquals("removed-in-a-later-catalog", import.skipped.single().id)
        assertEquals(ProfileSkipReason.NOT_IN_CATALOG, import.skipped.single().reason)
    }

    @Test
    fun `a newer file is refused instead of half read`() {
        val raw = """
            {"format":"${ProfileFileCodec.FORMAT}","version":99,"tweaks":["${settings.id}"]}
        """.trimIndent()
        val result = ProfileFileCodec.decode(raw)
        assertEquals(
            ProfileFileCodec.Reason.TOO_NEW,
            (result as ProfileFileCodec.Result.Failed).reason,
        )
    }
}
