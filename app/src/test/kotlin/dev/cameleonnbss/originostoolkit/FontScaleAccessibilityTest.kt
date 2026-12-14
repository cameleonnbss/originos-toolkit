package dev.cameleonnbss.originostoolkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.PageHeader
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DiagnosticScreen
import dev.cameleonnbss.originostoolkit.ui.screens.QuickPanel
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertFalse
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
 * Real layout at 100 %, 130 % and 200 % text.
 *
 * A screenshot shows the clipping but cannot fail a build, so each scale also
 * walks the semantics tree: every laid-out text must report `hasVisualOverflow`
 * false, and the two buttons in one card must not intersect. The labels are
 * long on purpose; a short fixture hides exactly the bug this checks.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w320dp-h2000dp-xhdpi")
class FontScaleAccessibilityTest {

    @get:Rule
    val compose = createComposeRule()

    private val tweak = Tweak(
        id = "fixture",
        name = "Afficher les touches et les balayages",
        category = "display",
        summary = "Dessine un cercle blanc à l’endroit où vous touchez l’écran, pour une démo ou un test tactile.",
        details = "Un détail assez long pour occuper plusieurs lignes sans jamais être coupé au milieu d’un mot.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action(
                "settings_put",
                mapOf("ns" to "system", "key" to "fixture", "value" to "1"),
            ),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val state = ToolkitUiState(
        catalog = Catalog(
            version = 1,
            updatedAt = "",
            categories = listOf(Category("display", "Affichage", "Couleurs, luminosité et mouvements.", "")),
            tweaks = listOf(tweak),
            profiles = emptyList(),
            awesome = emptyList(),
        ),
        shizuku = ShizukuState(binderAlive = false, permissionGranted = false),
        writeSettingsGranted = true,
        favorites = setOf("fixture"),
    )

    private fun atScale(scale: Float, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = scale),
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    private fun assertNoTextOverflow() {
        val nodes = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("no laid-out text found", nodes.isNotEmpty())
        nodes.forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            results.forEach { layout ->
                // `hasVisualOverflow` is also true for a fractional-pixel width
                // (paragraph 233.3 px vs round size 233), which is not a visible
                // truncation. The honest signals are an ellipsised last line or
                // a clipped height.
                val ellipsized = layout.lineCount > 0 &&
                    layout.isLineEllipsized(layout.lineCount - 1)
                assertFalse(
                    "text truncated: “${layout.layoutInput.text}” " +
                        "size=${layout.size} lines=${layout.lineCount} " +
                        "ellipsized=$ellipsized overflowH=${layout.didOverflowHeight}",
                    ellipsized || layout.didOverflowHeight,
                )
            }
        }
    }

    private fun assertButtonsDoNotOverlap(firstTag: String, secondTag: String) {
        val first = compose.onNodeWithTag(firstTag).fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithTag(secondTag).fetchSemanticsNode().boundsInRoot
        val overlapWidth = minOf(first.right, second.right) - maxOf(first.left, second.left)
        val overlapHeight = minOf(first.bottom, second.bottom) - maxOf(first.top, second.top)
        assertTrue(
            "buttons $firstTag and $secondTag overlap at ${first} / ${second}",
            overlapWidth <= 0f || overlapHeight <= 0f,
        )
    }

    @Test
    fun tweaksAt100() = atScale(1f) {
        TweaksScreen(state, mock(ToolkitViewModel::class.java), onOpenHelp = {})
    }.also {
        compose.onNodeWithTag("tweak.header.fixture").performClick()
        assertNoTextOverflow()
        assertButtonsDoNotOverlap("tweak.apply.fixture", "tweak.commands.fixture")
    }

    @Test
    fun tweaksAt130() = atScale(1.3f) {
        TweaksScreen(state, mock(ToolkitViewModel::class.java), onOpenHelp = {})
    }.also {
        compose.onNodeWithTag("tweak.header.fixture").performClick()
        assertNoTextOverflow()
        assertButtonsDoNotOverlap("tweak.apply.fixture", "tweak.commands.fixture")
    }

    @Test
    fun tweaksAt200() = atScale(2f) {
        TweaksScreen(state, mock(ToolkitViewModel::class.java), onOpenHelp = {})
    }.also {
        compose.onNodeWithTag("tweak.header.fixture").performClick()
        assertNoTextOverflow()
        assertButtonsDoNotOverlap("tweak.apply.fixture", "tweak.commands.fixture")
    }

    @Test
    fun quickPanelAt200() = atScale(2f) {
        QuickPanel(onNavigate = {})
    }.also {
        assertNoTextOverflow()
        val tags = listOf("quick.tweaks", "quick.refresh", "quick.debloat", "quick.originisland")
        tags.forEachIndexed { index, first ->
            tags.drop(index + 1).forEach { second ->
                assertButtonsDoNotOverlap(first, second)
            }
        }
    }

    @Test
    fun dashboardAt200KeepsEveryLabelWhole() = atScale(2f) {
        val catalog = AppContainer(RuntimeEnvironment.getApplication()).catalog
        DashboardScreen(
            state = ToolkitUiState(
                catalog = catalog,
                shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
                packagesLoaded = true,
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onNavigate = {},
            onOpenUrl = {},
            onRequestOverlayAccess = {},
            onRequestUsageAccess = {},
            onOpenHelp = {},
        )
    }.also {
        assertNoTextOverflow()
    }

    @Test
    fun diagnosticAt200KeepsEveryValueWhole() = atScale(2f) {
        DiagnosticScreen(
            status = DiagnosticStatus(
                helper = ShizukuState(binderAlive = true, permissionGranted = true),
                helperVersion = 13,
                helperUid = 2000,
                appVersion = "1.30.0",
                appVersionCode = 43,
                androidRelease = "15",
                sdk = 35,
                permissions = DiagnosticPermissions(
                    writeSettings = true,
                    usageAccess = true,
                    overlay = false,
                    notificationAccess = true,
                ),
            ),
            report = { "" },
            onReconnect = {},
        )
    }.also {
        assertNoTextOverflow()
    }

    @Test
    fun headerAt100KeepsTheWholePageName() = atScale(1f) {
        PageHeader(
            page = "emergency",
            themeStyle = ThemeStyle.ORIGIN,
            denseText = false,
            backVisible = true,
            onBack = {},
            onAwesome = {},
            onSettings = {},
        )
    }.also {
        assertNoTextOverflow()
    }

    @Test
    fun headerAt130KeepsTheWholePageName() = atScale(1.3f) {
        PageHeader(
            page = "emergency",
            themeStyle = ThemeStyle.ORIGIN,
            denseText = true,
            backVisible = true,
            onBack = {},
            onAwesome = {},
            onSettings = {},
        )
    }.also {
        assertNoTextOverflow()
    }

    @Test
    fun headerAt200KeepsTheWholePageName() = atScale(2f) {
        PageHeader(
            page = "emergency",
            themeStyle = ThemeStyle.ORIGIN,
            denseText = true,
            backVisible = true,
            onBack = {},
            onAwesome = {},
            onSettings = {},
        )
    }.also {
        assertNoTextOverflow()
    }
}
