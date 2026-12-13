package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.TweakUndo
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.ui.components.MessageSnackbarEffect
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole undo path reaches the snackbar without a phone: real catalog, a
 * fake settings namespace, the real engine and the real Compose host.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h900dp-xhdpi")
class SnackbarUndoTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val catalog: Catalog = run {
        val dir = requireNotNull(System.getProperty("originos.catalog.dir"))
        CatalogParser.parse(
            tweaksDoc = JSONObject(File(dir, "tweaks.json").readText()),
            profilesDoc = JSONObject(File(dir, "profiles.json").readText()),
            awesomeDoc = JSONObject(File(dir, "awesome.json").readText()),
        )
    }

    @Test
    fun `the restored value is shown in the snackbar`() {
        val settings = ThreeKeySettings(mapOf("show_touches" to "0"))
        val engine = TweakEngine(ThreeKeyProvider(settings), ThreeKeyJournal())
        val tweak = requireNotNull(catalog.tweak("show-touches"))

        assertTrue(engine.apply(tweak).ok)
        assertEquals("1", settings.values["show_touches"])

        val outcome = TweakUndo(engine, catalog, context).perform(tweak.id)
        assertTrue(outcome.result.ok)
        assertEquals("0", settings.values["show_touches"])

        val message = requireNotNull(outcome.message)
        assertTrue(message, message.contains("Valeurs remises"))
        assertTrue(message, message.contains("show_touches=0"))

        var shown = false
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                val hostState = remember { SnackbarHostState() }
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState) },
                ) { innerPadding ->
                    Box(Modifier.fillMaxSize().padding(innerPadding)) {
                        MessageSnackbarEffect(
                            message = message,
                            hostState = hostState,
                            onShown = { shown = true },
                        )
                    }
                }
            }
        }

        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText(message, substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        assertTrue("the message was never acknowledged", shown)
    }
}
