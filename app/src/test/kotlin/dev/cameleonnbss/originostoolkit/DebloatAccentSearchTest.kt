package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A package label with accents is found without typing them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class DebloatAccentSearchTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val state = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        installed = setOf("com.example.settings", "com.example.screen", "com.example.clock"),
        packageLabels = mapOf(
            "com.example.settings" to "Réglages",
            "com.example.screen" to "Écran",
            "com.example.clock" to "Horloge",
        ),
        packagesLoaded = true,
        packagesViaShell = true,
    )

    @Test
    fun debloatSearchIgnoresAccents() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DebloatScreen(
                    state = state,
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                )
            }
        }
        compose.onNodeWithTag("filter.installed").performClick()

        compose.onNodeWithTag("search.field").performTextReplacement("reglages")
        compose.onNodeWithTag("debloat.pkg.com.example.settings").assertExists()
        compose.onNodeWithTag("debloat.pkg.com.example.screen").assertDoesNotExist()

        compose.onNodeWithTag("search.field").performTextReplacement("ECRAN")
        compose.onNodeWithTag("debloat.pkg.com.example.screen").assertExists()
        compose.onNodeWithTag("debloat.pkg.com.example.settings").assertDoesNotExist()
    }
}
