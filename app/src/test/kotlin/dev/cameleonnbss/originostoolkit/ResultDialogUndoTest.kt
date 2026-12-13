package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.cameleonnbss.originostoolkit.core.TweakResult
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.components.ResultDialog
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** After applying, the result dialog itself offers the undo. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h1000dp-xhdpi")
class ResultDialogUndoTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val result = TweakResult(
        tweakId = "show-touches",
        name = "Afficher les touches",
        steps = emptyList(),
    )

    @Test
    fun aSuccessfulApplyOffersAnnuler() {
        var reverted = false
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                ResultDialog(
                    result = result,
                    onDismiss = {},
                    onRevert = { reverted = true },
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.action_revert)).performClick()
        assertTrue(reverted)
    }

    @Test
    fun noUndoActionWhenTheCallerHasNone() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                ResultDialog(result = result, onDismiss = {})
            }
        }

        compose.onNodeWithText(context.getString(R.string.action_revert)).assertDoesNotExist()
    }
}
