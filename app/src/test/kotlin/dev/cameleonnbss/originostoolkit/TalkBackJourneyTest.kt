package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.content.res.Configuration
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.MessageDialog
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.screens.AppRow
import dev.cameleonnbss.originostoolkit.ui.screens.AppPickerChips
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * The TalkBack journey at 200 % text: every control the user meets on the main
 * paths is reached at double font size and read through Compose's merged
 * semantics tree, which is what the screen reader consumes.
 *
 * This complements `OverflowAuditTest` (all 21 surfaces in three looks and
 * three languages, now also checking that every clickable node has a useful
 * spoken label). Here the controls that needed a dedicated TalkBack label are
 * checked directly: switches on the Dashboard, Settings, Refresh and Origin
 * Island, the radio pickers for the launcher icon and refresh rate, the island
 * app chips, and the dialog buttons.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w320dp-h4000dp-xhdpi")
class TalkBackJourneyTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun localized(tag: String): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return context.createConfigurationContext(config)
    }

    private fun at200(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f),
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }

    private fun state() = ToolkitUiState(
        catalog = AppContainer(context).catalog,
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        packagesLoaded = true,
    )

    private fun mountSettings(pane: String? = null) {
        val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle: Lifecycle =
                LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        }
        val backOwner = object : OnBackPressedDispatcherOwner {
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
            override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        }
        val resultOwner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) = Unit
            }
        }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f),
                LocalOnBackPressedDispatcherOwner provides backOwner,
                LocalActivityResultRegistryOwner provides resultOwner,
                LocalLifecycleOwner provides lifecycleOwner,
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    Box(Modifier.fillMaxSize()) {
                        SettingsScreen(
                            state = state(),
                            viewModel = mock(ToolkitViewModel::class.java),
                            prefs = Prefs(context),
                            onOpenUrl = {},
                            onNavigate = {},
                            onRequestOverlayAccess = {},
                            onRequestUsageAccess = {},
                            permissions = PermissionsState(false, false),
                            initialPane = pane,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun dashboardSwitchesCarryTheRowNameAndToggleState() {
        val viewModel = mock(ToolkitViewModel::class.java)
        at200 {
            DashboardScreen(
                state = state(),
                viewModel = viewModel,
                onNavigate = {},
                onOpenUrl = {},
                onRequestOverlayAccess = {},
                onRequestUsageAccess = {},
                onOpenHelp = {},
            )
        }

        listOf(R.string.dash_overlay_title, R.string.dash_watcher_title).forEach { title ->
            compose.onNodeWithContentDescription(context.getString(title))
                .assertHasClickAction()
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
        }
        compose.onNodeWithContentDescription(context.getString(R.string.dash_overlay_title))
            .performClick()
        verify(viewModel).toggleOverlay()
    }

    @Test
    fun settingsSwitchesHaveNamesInBothPanes() {
        Prefs(context).apply {
            experimentalEnabled = false
            verifiedOnly = true
            advancedMode = false
            darkScheduleEnabled = false
        }
        mountSettings("BEHAVIOUR")
        listOf(R.string.prefs_row_experimental, R.string.prefs_row_verified, R.string.prefs_row_advanced)
            .forEach { title ->
                compose.onNodeWithContentDescription(context.getString(title))
                    .assertHasClickAction()
                    .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
            }
    }

    @Test
    fun darkScheduleSwitchHasItsName() {
        Prefs(context).apply {
            darkScheduleEnabled = false
            iconStyle = "gauge"
        }
        mountSettings("APPEARANCE")
        compose.onNodeWithContentDescription(context.getString(R.string.prefs_dark_schedule))
            .assertHasClickAction()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
    }

    @Test
    fun iconPickerIsARadioGroupWithNamesAndASelectedChoice() {
        Prefs(context).iconStyle = "gauge"
        mountSettings("APPEARANCE")

        compose.onNodeWithTag("prefs.icon.gauge", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
        compose.onNodeWithTag("prefs.icon.gauge", useUnmergedTree = true)
            .assertContentDescriptionEquals(
                context.getString(R.string.prefs_icon_gauge) + ". " +
                    context.getString(R.string.prefs_icon_gauge_desc),
            )
        compose.onNodeWithTag("prefs.icon.prism", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
        compose.onNodeWithTag("prefs.icon.hairline", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
    }

    @Test
    fun refreshSwitchAndRatePickerSpeakTheirState() {
        Prefs(context).apply {
            refreshWatcherEnabled = false
            defaultRefreshRate = 0
            setPerAppRate("com.example.camera", 60)
        }
        val viewModel = mock(ToolkitViewModel::class.java)
        val refreshState = state().copy(
            apps = listOf(AppEntry("com.example.camera", "Appareil photo")),
            supportedRates = listOf(60f, 120f, 144f),
            currentRefreshRate = 120f,
            perAppRates = mapOf("com.example.camera" to 60),
            watcherEnabled = false,
        )
        at200 {
            RefreshScreen(
                state = refreshState,
                viewModel = viewModel,
                onRequestUsageAccess = {},
                onOpenHelp = {},
            )
        }

        compose.onNodeWithContentDescription(context.getString(R.string.refresh_watcher_row))
            .assertHasClickAction()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))

        compose.onNodeWithTag("refresh.app.com.example.camera").performClick()

        compose.onNodeWithTag("rate.option.60")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
            .assertTextContains("60 Hz")
        compose.onNodeWithTag("rate.option.120")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
            .assertTextContains("120 Hz")
        compose.onNodeWithTag("rate.option.144")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
            .performClick()
        verify(viewModel).setPerAppRate("com.example.camera", 144)
    }

    @Test
    fun islandAppChipsAreNamedCheckboxesWithSelectedState() {
        var picked: String? = null
        at200 {
            AppPickerChips(
                picked = listOf("com.example.chat"),
                onPick = { picked = it },
                onTemplateRequest = {},
                installedApps = listOf(
                    AppRow("com.example.chat", "Messagerie"),
                    AppRow("com.example.maps", "Cartes"),
                ),
                iconFor = { null },
                labelFor = { it },
                filter = null,
            )
        }

        compose.onNodeWithTag("island.app.com.example.chat")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsSelected()
            .assertContentDescriptionEquals("Messagerie")
        compose.onNodeWithTag("island.app.com.example.maps")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsNotSelected()
            .assertContentDescriptionEquals("Cartes")
            .performClick()
        assertEquals("com.example.maps", picked)
    }

    @Test
    fun originIslandRecastSwitchHasItsName() {
        Prefs(context).islandRecastEnabled = false
        at200 { OriginIslandScreen() }
        compose.onNodeWithContentDescription(context.getString(R.string.island_recast_switch))
            .assertHasClickAction()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
    }

    @Test
    fun dialogButtonsNameTheirActionInEveryLanguage() {
        val closeByLocale = listOf("fr", "en", "zh").associateWith { tag ->
            localized(tag).getString(R.string.action_close).trim()
        }
        closeByLocale.forEach { (tag, label) ->
            assertTrue("$tag close label too short: $label", label.length >= 2)
            assertNotEquals("OK", label)
        }
        assertEquals("Fermer", closeByLocale["fr"])
        assertEquals("Close", closeByLocale["en"])
        assertEquals("关闭", closeByLocale["zh"])

        at200 { MessageDialog("Un message important pour l’utilisateur.", onDismiss = {}) }
        compose.onNodeWithText(closeByLocale.getValue("fr"))
            .assertHasClickAction()
        assertTrue(
            "the old short OK button must be gone",
            compose.onAllNodesWithText("OK").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun confirmDialogUsesLongEnoughLabelsAt200() {
        at200 {
            ConfirmDialog(
                title = "Confirmer",
                body = "Cette action change un réglage système.",
                confirmLabel = "Appliquer quand même",
                onConfirm = {},
                onDismiss = {},
            )
        }
        compose.onNodeWithText("Appliquer quand même").assertHasClickAction()
        compose.onNodeWithText(context.getString(R.string.comp_cancel)).assertHasClickAction()
    }
}
