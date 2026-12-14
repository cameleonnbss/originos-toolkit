package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.FirstStepsProgress
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.screens.AboutPane
import dev.cameleonnbss.originostoolkit.ui.screens.FirstStepsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class FirstStepsUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aCompletePageShowsThreeDoneStepsAndFinishes() {
        var closed = false
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                FirstStepsScreen(
                    progress = FirstStepsProgress(
                        helperReady = true,
                        permissionReady = true,
                        firstTweakApplied = true,
                    ),
                    onOpenHelp = {},
                    onRetryHelper = {},
                    onRequestSettings = {},
                    onOpenTweaks = {},
                    onClose = { closed = true },
                )
            }
        }

        listOf("helper", "permission", "tweak").forEach { step ->
            compose.onNodeWithTag("firststeps.state.$step")
                .assertTextContains("Fait")
        }
        compose.onNodeWithText("3 sur 3 fait").assertExists()
        compose.onNodeWithTag("firststeps.finish").performClick()
        assertTrue(closed)
    }

    @Test
    fun aboutOpensThePageAgainAfterItWasClosed() {
        var opened = 0
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AboutPane(onOpenUrl = {}, onOpenFirstSteps = { opened++ })
                }
            }
        }

        compose.onNodeWithText("Premiers pas").performScrollTo().performClick()
        assertTrue(opened == 1)
    }
}
