package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.DangerConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.DangerProfileDialog
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileFilesScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * The worst layout: 320 dp wide and the Android font at 200 %.
 *
 * These are visual proofs, not interaction tests. They cover the new Shizuku
 * empty state in all three looks, the profile page (which had no 2x render), and
 * the danger dialog that is now the last step before a risky write.
 */
class AccessibilityPreviewTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            screenWidth = 320,
            screenHeight = 2600,
            xdpi = 160,
            ydpi = 160,
            density = Density(160),
            fontScale = 2f,
        ),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun state() = ToolkitUiState(
        catalog = AppContainer(paparazzi.context).catalog,
        shizuku = ShizukuState(),
        packagesLoaded = true,
    )

    private fun shot(name: String, style: ThemeStyle, content: @Composable () -> Unit) {
        paparazzi.snapshot(name = name) {
            ToolkitTheme(style, ThemeMode.LIGHT) {
                Box(Modifier.fillMaxSize().background(Color(0xFFEDF0F4))) {
                    content()
                }
            }
        }
    }

    @Test
    fun emptyStateOrigin() = shot("shizuku-empty-origin-2x", ThemeStyle.ORIGIN) {
        ShizukuEmptyState(state = state(), onRetry = {}, onOpenHelp = {}, modifier = Modifier.padding(16.dp))
    }

    @Test
    fun emptyStateExpressive() = shot("shizuku-empty-expressive-2x", ThemeStyle.EXPRESSIVE) {
        ShizukuEmptyState(state = state(), onRetry = {}, onOpenHelp = {}, modifier = Modifier.padding(16.dp))
    }

    @Test
    fun emptyStateGlass() = shot("shizuku-empty-glass-2x", ThemeStyle.GLASS) {
        ShizukuEmptyState(state = state(), onRetry = {}, onOpenHelp = {}, modifier = Modifier.padding(16.dp))
    }

    @Test
    fun profilesAtLargeFont() = shot("profiles-320-2x", ThemeStyle.ORIGIN) {
        ProfileFilesScreen(
            state = state(),
            viewModel = mock(ToolkitViewModel::class.java),
            onBack = {},
            onOpenHelp = {},
        )
    }

    @Test
    fun dangerDialogAtLargeFont() = shot("danger-confirm-320-2x", ThemeStyle.ORIGIN) {
        DangerConfirmDialog(
            tweak = requireNotNull(AppContainer(paparazzi.context).catalog.tweak("density-compact")),
            onConfirm = {},
            onDismiss = {},
        )
    }

    @Test
    fun profileDangerAtLargeFont() = shot("danger-profile-320-2x", ThemeStyle.ORIGIN) {
        val catalog = AppContainer(paparazzi.context).catalog
        DangerProfileDialog(
            profileName = "Privacy hardened",
            tweaks = listOf(requireNotNull(catalog.tweak("private-dns-adguard"))),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
