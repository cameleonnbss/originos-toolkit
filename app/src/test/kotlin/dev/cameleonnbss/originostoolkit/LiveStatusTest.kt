package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.cameleonnbss.originostoolkit.core.DeviceMetrics
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.LiveStatusStrip
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The live battery, storage and RAM tiles on Home, in French at 400 dp. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h1600dp-xhdpi")
class LiveStatusTest {

    @get:Rule
    val compose = createComposeRule()

    private val gib = 1024L * 1024 * 1024

    private val snapshot = DeviceSnapshot(
        model = "V2547A",
        brand = "vivo",
        manufacturer = "vivo",
        androidRelease = "15",
        sdk = 35,
        batteryPercent = 85,
        charging = true,
        storageFreeBytes = 51L * gib,
        storageTotalBytes = 128L * gib,
        ramFreeBytes = 4L * gib,
        ramTotalBytes = 8L * gib,
    )

    @Test
    fun gigabytesUseAndroidUnitsAndOneDecimal() {
        assertEquals(2f, DeviceMetrics.gigabytes(2L * gib), 0.001f)
        assertEquals(0.5f, DeviceMetrics.gigabytes(gib / 2), 0.001f)
        assertEquals(0f, DeviceMetrics.gigabytes(0), 0.001f)
    }

    @Test
    fun theDashboardShowsTheThreeLiveTilesWithTheirRealValues() {
        val context = RuntimeEnvironment.getApplication()
        val catalog = dev.cameleonnbss.originostoolkit.core.AppContainer(context).catalog
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DashboardScreen(
                    state = ToolkitUiState(
                        catalog = catalog,
                        snapshot = snapshot,
                        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                        writeSettingsGranted = true,
                    ),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onNavigate = {},
                    onOpenUrl = {},
                    onRequestOverlayAccess = {},
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }

        compose.onNodeWithTag("dash.status.battery").assertExists()
        compose.onNodeWithTag("dash.status.storage").assertExists()
        compose.onNodeWithTag("dash.status.ram").assertExists()
        compose.onNodeWithText("Batterie").assertExists()
        compose.onNodeWithText("85 %").assertExists()
        compose.onNodeWithText("En charge").assertExists()
        compose.onNodeWithText("Stockage").assertExists()
        compose.onNodeWithText("51,0 Go").assertExists()
        compose.onNodeWithText("sur 128,0 Go").assertExists()
        compose.onNodeWithText("Mémoire").assertExists()
        compose.onNodeWithText("4,0 Go").assertExists()
        compose.onNodeWithText("sur 8,0 Go").assertExists()
    }

    @Test
    fun aPhoneThatReportsNothingDrawsNoEmptyTiles() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize()) {
                    LiveStatusStrip(DeviceSnapshot())
                    Text("empty")
                }
            }
        }
        compose.onNodeWithTag("dash.status.battery").assertDoesNotExist()
        compose.onNodeWithTag("dash.status.storage").assertDoesNotExist()
        compose.onNodeWithTag("dash.status.ram").assertDoesNotExist()
        compose.onNodeWithText("empty").assertExists()
    }
}
