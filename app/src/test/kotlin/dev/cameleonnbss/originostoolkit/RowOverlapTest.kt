package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The layout contract of issue #19: rows are a vertical list, never stacked on
 * the same coordinates. Each row's top must sit at or below the previous row's
 * bottom, and a trailing button at a large font moves under the text.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w360dp-h2400dp-xhdpi")
class RowOverlapTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val catalog get() = AppContainer(context).catalog

    private fun assertOneBelowAnother(first: String, second: String) {
        val a = compose.onNodeWithTag(first).fetchSemanticsNode().boundsInRoot
        val b = compose.onNodeWithTag(second).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "$first bottom=${a.bottom} must be at or above $second top=${b.top}",
            b.top >= a.bottom - 0.5f,
        )
    }

    @Test
    fun installedPackageRowsKeepTheirOwnVerticalBands() {
        val packages = (0 until 85).map { "com.example.app" + it.toString().padStart(3, '0') }
        val labels = packages.associateWith { pkg -> "Appli " + pkg.takeLast(3) }
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DebloatScreen(
                    state = ToolkitUiState(
                        catalog = catalog,
                        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                        writeSettingsGranted = true,
                        installed = packages.toSet(),
                        packageLabels = labels,
                        packagesLoaded = true,
                        packagesViaShell = true,
                    ),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                )
            }
        }
        compose.onNodeWithTag("filter.installed").performClick()

        assertOneBelowAnother(
            "debloat.pkg.com.example.app000",
            "debloat.pkg.com.example.app001",
        )
        assertOneBelowAnother(
            "debloat.pkg.com.example.app001",
            "debloat.pkg.com.example.app002",
        )
        assertOneBelowAnother(
            "debloat.pkg.com.example.app002",
            "debloat.pkg.com.example.app003",
        )
    }

    @Test
    fun longRowsAtLargeFontPutTheirButtonUnderTheText() {
        val title = "Afficher les appuis tactiles sur tout l’écran"
        val description = "Un point apparaît sous chaque doigt pour montrer où le toucher est pris en compte."
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                    Column(Modifier.padding(16.dp)) {
                        SectionGroup(title = "Réglage") {
                            GroupRow(
                                title = title,
                                description = description,
                                modifier = Modifier.testTag("row.long"),
                                trailing = {
                                    Button(onClick = {}) { Text("Appliquer") }
                                },
                            )
                        }
                    }
                }
            }
        }

        val titleBounds = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot
        val descriptionBounds = compose.onNodeWithText(description).fetchSemanticsNode().boundsInRoot
        val buttonBounds = compose.onNodeWithText("Appliquer").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "description top=${descriptionBounds.top} must be below title bottom=${titleBounds.bottom}",
            descriptionBounds.top >= titleBounds.bottom - 0.5f,
        )
        assertTrue(
            "button top=${buttonBounds.top} must be below description bottom=${descriptionBounds.bottom}",
            buttonBounds.top >= descriptionBounds.bottom - 0.5f,
        )
    }
}
