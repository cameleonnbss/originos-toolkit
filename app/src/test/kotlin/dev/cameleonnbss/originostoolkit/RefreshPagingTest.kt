package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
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
 * The per-app picker shows 60 apps at a time; Show more reaches the rest
 * instead of silently dropping everything past the old 120-row cap.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class RefreshPagingTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val apps = (0 until 70).map { index ->
        val id = index.toString().padStart(3, '0')
        AppEntry("com.example.app$id", "Appli $id")
    }

    private fun state() = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        apps = apps,
    )

    private fun show() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                RefreshScreen(
                    state = state(),
                    viewModel = mock(ToolkitViewModel::class.java),
                    onRequestUsageAccess = {},
                    onOpenHelp = {},
                )
            }
        }
    }

    @Test
    fun theAppListShowsOnePageAtATimeAndShowMoreReachesTheRest() {
        show()

        compose.onNodeWithTag("refresh.app.com.example.app000").assertExists()
        compose.onNodeWithTag("refresh.app.com.example.app059").assertExists()
        compose.onNodeWithTag("refresh.app.com.example.app060").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.comp_show_more, 10)).assertExists()

        compose.onNodeWithTag("refresh.show_more").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        compose.onNodeWithTag("refresh.app.com.example.app060").assertExists()
        compose.onNodeWithTag("refresh.app.com.example.app069").assertExists()
        compose.onNodeWithTag("refresh.show_more").assertDoesNotExist()
    }

    @Test
    fun aNewQueryStartsAgainFromTheFirstPage() {
        show()
        compose.onNodeWithTag("refresh.show_more").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag("refresh.app.com.example.app069").assertExists()

        compose.onNodeWithTag("search.field").performTextReplacement("Appli")
        compose.waitForIdle()

        compose.onNodeWithTag("refresh.app.com.example.app060").assertDoesNotExist()
        compose.onNodeWithTag("refresh.show_more").assertExists()
    }
}
