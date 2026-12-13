package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuApp
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuGate
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuNeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuGateTest {

    private fun state(shizuku: ShizukuState) = ToolkitUiState(
        catalog = dev.cameleonnbss.originostoolkit.core.model.Catalog(
            version = 1,
            updatedAt = "",
            categories = emptyList(),
            tweaks = emptyList(),
            profiles = emptyList(),
            awesome = emptyList(),
        ),
        shizuku = shizuku,
    )

    @Test
    fun `a stopped Shizuku shows the start state`() {
        assertEquals(ShizukuNeed.START, ShizukuGate.need(state(ShizukuState())))
    }

    @Test
    fun `a running Shizuku without permission shows the permission state`() {
        assertEquals(
            ShizukuNeed.PERMISSION,
            ShizukuGate.need(state(ShizukuState(binderAlive = true, permissionGranted = false))),
        )
    }

    @Test
    fun `a ready Shizuku shows no empty state`() {
        assertEquals(
            ShizukuNeed.NONE,
            ShizukuGate.need(state(ShizukuState(binderAlive = true, permissionGranted = true))),
        )
    }

    @Test
    fun `the open button has a package and an https fallback`() {
        assertTrue(ShizukuApp.PACKAGE.contains("shizuku"))
        assertTrue(ShizukuApp.GUIDE_URL.startsWith("https://"))
    }
}
