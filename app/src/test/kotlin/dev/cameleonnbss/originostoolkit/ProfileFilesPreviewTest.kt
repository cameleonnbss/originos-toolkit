package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ProfileFileCodec
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileFilesScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileReportDialog
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class ProfileFilesPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 400,
            screenHeight = 1700,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 1f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun state() = ToolkitUiState(
        catalog = AppContainer(paparazzi.context).catalog,
        shizuku = ShizukuState(),
    )

    @Test
    fun profileList() {
        val viewModel = mock(ToolkitViewModel::class.java)
        paparazzi.snapshot(name = "profiles-list") {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    ProfileFilesScreen(
                        state = state(),
                        viewModel = viewModel,
                        onBack = {},
                    )
                }
            }
        }
    }

    @Test
    fun realFileReadAndIgnoredReport() {
        val appState = state()
        val profile = appState.catalog.profiles.first()
        val exported = ProfileFileCodec.build(profile, appState.catalog) { false }
        val file = File.createTempFile("originos-profile-preview-", ".json")
        try {
            file.writeText(ProfileFileCodec.encode(exported))
            val decoded = ProfileFileCodec.decode(file.readText())
            assertTrue(decoded is ProfileFileCodec.Result.Ok)
            val parsed = (decoded as ProfileFileCodec.Result.Ok).profile
            val imported = ProfileFileCodec.resolve(parsed, appState.catalog) { false }

            paparazzi.snapshot(name = "profiles-import-report") {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    ProfileReportDialog(
                        title = "Import “${imported.name}”",
                        body = "No tweak in this file can run here.",
                        included = emptyList(),
                        skipped = imported.skipped,
                        note = null,
                        confirmLabel = "Apply (0)",
                        confirmEnabled = false,
                        onConfirm = {},
                        onDismiss = {},
                    )
                }
            }
        } finally {
            file.delete()
        }
    }
}
