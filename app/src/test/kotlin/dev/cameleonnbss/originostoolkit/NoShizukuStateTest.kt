package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoShizukuStateTest {

    private val shellTweak = Tweak(
        id = "shell-tweak",
        name = "Shell tweak",
        category = "test",
        summary = "",
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SHIZUKU,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(Action("pm_disable", mapOf("pkg" to "com.example"))),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val settingsTweak = Tweak(
        id = "settings-tweak",
        name = "Settings tweak",
        category = "test",
        summary = "",
        details = "",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24")),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val catalog = Catalog(
        version = 1,
        updatedAt = "",
        categories = emptyList(),
        tweaks = listOf(shellTweak, settingsTweak),
        profiles = emptyList(),
        awesome = emptyList(),
    )

    private val noAccess = ToolkitUiState(catalog = catalog, shizuku = ShizukuState())

    @Test
    fun `a shell tweak is disabled without Shizuku and names Shizuku`() {
        assertFalse(noAccess.canRun(shellTweak))
        assertEquals(R.string.tweaks_hint_shell, noAccess.accessHintRes(shellTweak))
    }

    @Test
    fun `a settings tweak is disabled without the grant and names the grant`() {
        assertFalse(noAccess.canRun(settingsTweak))
        assertEquals(R.string.tweaks_hint_settings, noAccess.accessHintRes(settingsTweak))
    }

    @Test
    fun `the settings grant is enough for a settings tweak`() {
        val granted = noAccess.copy(writeSettingsGranted = true)
        assertTrue(granted.canRun(settingsTweak))
        assertNull(granted.accessHintRes(settingsTweak))
        assertFalse(granted.canRun(shellTweak))
    }

    @Test
    fun `Shizuku is enough for both`() {
        val ready = noAccess.copy(shizuku = ShizukuState(binderAlive = true, permissionGranted = true))
        assertTrue(ready.canRun(shellTweak))
        assertTrue(ready.canRun(settingsTweak))
        assertNull(ready.accessHintRes(shellTweak))
    }

    @Test
    fun `root is reported off unless the detector says otherwise`() {
        assertFalse(noAccess.rootAvailable)
    }
}
