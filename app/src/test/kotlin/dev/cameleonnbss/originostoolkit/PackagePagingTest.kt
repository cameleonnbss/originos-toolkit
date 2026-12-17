package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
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

/**
 * All installed packages are reachable in pages, not cut at 200.
 *
 * Issue #19 showed "Showing the first 200 of 439 package(s)" on a single
 * stacked card. The installed list now opens with 80 rows, and each Show more
 * tap adds the next page until every package is visible.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class PackagePagingTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val catalog get() = AppContainer(context).catalog

    private val packages = (0 until 85).map { "com.example.app" + it.toString().padStart(3, '0') }
    private val labels = packages.associateWith { pkg -> "Appli " + pkg.takeLast(3) }

    private fun state() = ToolkitUiState(
        catalog = catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        installed = packages.toSet(),
        disabled = emptySet(),
        packageLabels = labels,
        packagesLoaded = true,
        packagesViaShell = true,
    )

    private fun show() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DebloatScreen(
                    state = state(),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onOpenHelp = {},
                )
            }
        }
        compose.onNodeWithTag("filter.installed").performClick()
    }

    @Test
    fun theInstalledListShowsOnePageAtATimeAndReachesEveryPackage() {
        show()

        compose.onNodeWithTag("debloat.pkg.com.example.app000").assertExists()
        compose.onNodeWithTag("debloat.pkg.com.example.app079").assertExists()
        compose.onNodeWithTag("debloat.pkg.com.example.app080").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.debloat_showing_count, 80, 85))
            .assertExists()
        compose.onNodeWithText(context.getString(R.string.comp_show_more, 5)).assertExists()

        compose.onNodeWithTag("debloat.show_more").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        compose.onNodeWithTag("debloat.pkg.com.example.app080").assertExists()
        compose.onNodeWithTag("debloat.pkg.com.example.app084").assertExists()
        compose.onNodeWithTag("debloat.show_more").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.debloat_count_packages, 85))
            .assertExists()
    }

    @Test
    fun anotherFilterStartsAgainFromTheFirstPage() {
        show()
        compose.onNodeWithTag("debloat.show_more").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("debloat.pkg.com.example.app084").assertExists()

        compose.onNodeWithTag("filter.catalog").performClick()
        compose.onNodeWithTag("filter.installed").performClick()

        compose.onNodeWithTag("debloat.pkg.com.example.app080").assertDoesNotExist()
        compose.onNodeWithTag("debloat.show_more").assertExists()
    }
}
