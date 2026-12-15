package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.AppRoutes
import dev.cameleonnbss.originostoolkit.ui.screens.AboutScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The dedicated About page names the installed version and the beta channel. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class AboutPageUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theAboutPageShowsTheVersionAndTheBetaChannel() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AboutScreen(onOpenUrl = {}, onOpenFirstSteps = {})
            }
        }

        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertExists()
        compose.onNodeWithText("Canal : Bêta").assertExists()
        compose.onNodeWithText("Bêta").assertExists()
        compose.onNodeWithText("Premiers pas").assertExists()
    }

    @Test
    fun theAboutRouteIsItsOwnPageWithABackArrow() {
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.ABOUT))
        assertTrue(!AppRoutes.isTopLevel(AppRoutes.ABOUT))
    }
}
