package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.DeviceProfile
import dev.cameleonnbss.originostoolkit.core.SupportReason
import dev.cameleonnbss.originostoolkit.core.SupportState
import dev.cameleonnbss.originostoolkit.core.TweakCompatibility
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Three simulated phones must produce three different, defensible verdicts. */
class CompatibilityTest {

    private fun tweak(verified: Boolean = true, originOs: List<String> = listOf("originos4", "originos5")) = Tweak(
        id = "fixture",
        name = "Fixture",
        category = "display",
        summary = "",
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SHIZUKU,
        verified = verified,
        declaredOneShot = false,
        originOs = originOs,
        actions = listOf(Action("shell", mapOf("command" to "settings put secure fixture 1"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private fun vivo(
        shell: Boolean = true,
        settings: Boolean = true,
        version: String? = "5.0.10",
        sdk: Int = 34,
    ) = DeviceProfile(
        manufacturer = "vivo",
        brand = "vivo",
        model = "V29",
        fingerprint = "vivo/V29",
        androidRelease = "14",
        sdk = sdk,
        originOsVersion = version,
        shellReady = shell,
        settingsGranted = settings,
    )

    private fun pixel() = DeviceProfile(
        manufacturer = "Google",
        brand = "google",
        model = "Pixel 8",
        fingerprint = "google/shiba",
        androidRelease = "15",
        sdk = 35,
        originOsVersion = null,
        shellReady = true,
        settingsGranted = true,
    )

    @Test
    fun `every catalog tweak declares at least one OriginOS version`() {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        val tweaks = JSONObject(File(dir, "tweaks.json").readText()).getJSONArray("tweaks")
        val missing = buildList {
            repeat(tweaks.length()) { index ->
                val row = tweaks.getJSONObject(index)
                if (row.optJSONArray("originOs")?.length()?.let { it > 0 } != true) {
                    add(row.optString("id", "index $index"))
                }
            }
        }
        assertTrue("tweaks without an OriginOS list: $missing", missing.isEmpty())
    }

    @Test
    fun `a supported vivo with the helper works`() {
        val support = TweakCompatibility.evaluate(tweak(), vivo())
        assertEquals(SupportState.WORKS, support.state)
        assertEquals(SupportReason.READY, support.reason)
    }

    @Test
    fun `a non-vivo phone is unsupported`() {
        val support = TweakCompatibility.evaluate(tweak(), pixel())
        assertEquals(SupportState.UNSUPPORTED, support.state)
        assertEquals(SupportReason.NOT_VIVO, support.reason)
    }

    @Test
    fun `a vivo without the helper is unsupported`() {
        val support = TweakCompatibility.evaluate(tweak(), vivo(shell = false))
        assertEquals(SupportState.UNSUPPORTED, support.state)
        assertEquals(SupportReason.HELPER_MISSING, support.reason)
    }

    @Test
    fun `an unreadable OriginOS version is only to verify`() {
        val support = TweakCompatibility.evaluate(tweak(), vivo(version = null))
        assertEquals(SupportState.VERIFY, support.state)
        assertEquals(SupportReason.ORIGINOS_UNKNOWN, support.reason)
    }

    @Test
    fun `a known but unlisted OriginOS version is unsupported`() {
        val support = TweakCompatibility.evaluate(tweak(), vivo(version = "3.0.1"))
        assertEquals(SupportState.UNSUPPORTED, support.state)
        assertEquals(SupportReason.VERSION_NOT_LISTED, support.reason)
    }

    @Test
    fun `an unverified tweak is to verify even on a good phone`() {
        val support = TweakCompatibility.evaluate(tweak(verified = false), vivo())
        assertEquals(SupportState.VERIFY, support.state)
        assertEquals(SupportReason.NOT_VERIFIED, support.reason)
    }

    @Test
    fun `an old Android is unsupported before any other rule`() {
        val support = TweakCompatibility.evaluate(tweak(), vivo(sdk = 28))
        assertEquals(SupportState.UNSUPPORTED, support.state)
        assertEquals(SupportReason.ANDROID_TOO_OLD, support.reason)
    }

    @Test
    fun `an empty test profile is unknown, not a false non-vivo verdict`() {
        val support = TweakCompatibility.evaluate(tweak(), DeviceProfile())
        assertEquals(SupportState.VERIFY, support.state)
    }
}
