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
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.core.AboutFacts
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.FirstStepsProgress
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.AboutScreen
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DiagnosticScreen
import dev.cameleonnbss.originostoolkit.ui.screens.EmergencyRollbackScreen
import dev.cameleonnbss.originostoolkit.ui.screens.FirstStepsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.HelpScreen
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileFilesScreen
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w320dp-h4000dp-xhdpi")
class OverflowAuditTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Case(val style: ThemeStyle, val locale: String)

    private val cases = ThemeStyle.values().flatMap { style ->
        listOf("fr", "en", "zh").map { Case(style, it) }
    }

    private fun <T> SemanticsNode.optional(key: SemanticsPropertyKey<T>): T? =
        if (config.contains(key)) config[key] else null

    private fun localized(context: Context, tag: String): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return context.createConfigurationContext(config)
    }

    private fun audit(tag: String, content: @Composable (Context) -> Unit) {
        var case by mutableStateOf(cases.first())
        compose.setContent {
            val selected = case
            val base = LocalContext.current
            val localized = remember(selected.locale) { localized(base, selected.locale) }
            val config = localized.resources.configuration
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides config,
                LocalDensity provides Density(density = density.density, fontScale = 2f),
            ) {
                ToolkitTheme(selected.style, ThemeMode.LIGHT) {
                    AuraBackground(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize()) { content(localized) }
                    }
                }
            }
        }
        val failures = mutableListOf<String>()
        cases.forEach { next ->
            case = next
            compose.waitForIdle()
            val nodes = compose.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
                useUnmergedTree = true,
            ).fetchSemanticsNodes()
            val laidOut = mutableListOf<Pair<String, androidx.compose.ui.geometry.Rect>>()
            nodes.forEach { node ->
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                results.forEach { layout ->
                    val ellipsized = layout.lineCount > 0 &&
                        layout.isLineEllipsized(layout.lineCount - 1)
                    if (ellipsized || layout.didOverflowHeight) {
                        failures += "${next.style.id}/${next.locale}: “${layout.layoutInput.text}” " +
                            "ellipsized=$ellipsized overflowH=${layout.didOverflowHeight} " +
                            "lines=${layout.lineCount} size=${layout.size}"
                    }
                    val bounds = node.boundsInRoot
                    if (bounds.width > 0f && bounds.height > 0f) {
                        laidOut += layout.layoutInput.text.toString() to bounds
                    }
                }
            }
            val genericShortLabels = setOf("ok", "okay", "x", "✓", "—", "-", "...")
            val interactive = compose.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick),
                useUnmergedTree = false,
            ).fetchSemanticsNodes()
            interactive.forEach { node ->
                val bounds = node.boundsInRoot
                if (bounds.width <= 0f || bounds.height <= 0f) return@forEach
                val text = node.optional(SemanticsProperties.Text)
                    ?.joinToString(" ") { it.text }.orEmpty()
                val description = node.optional(SemanticsProperties.ContentDescription)
                    ?.joinToString(" ").orEmpty()
                val editable = node.optional(SemanticsProperties.EditableText)?.text.orEmpty()
                val state = node.optional(SemanticsProperties.StateDescription).orEmpty()
                val label = listOf(text, description, editable, state)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .joinToString(" · ")
                val cleaned = label.replace(Regex("[\\s·.,:;!?()\\[\\]]"), "")
                if (cleaned.isEmpty()) {
                    failures += "${next.style.id}/${next.locale}: clickable without label " +
                        "role=${node.optional(SemanticsProperties.Role)} bounds=$bounds"
                } else if (cleaned.length < 2 || cleaned.lowercase() in genericShortLabels) {
                    failures += "${next.style.id}/${next.locale}: clickable label too short: “$label” bounds=$bounds"
                }
                val role = node.optional(SemanticsProperties.Role)
                val stateful = node.optional(SemanticsProperties.Selected) != null ||
                    node.optional(SemanticsProperties.ToggleableState) != null
                if ((role == Role.Switch || role == Role.Checkbox || role == Role.RadioButton) && !stateful) {
                    failures += "${next.style.id}/${next.locale}: $role without selected/toggle state: “$label”"
                }
            }
            for (i in laidOut.indices) {
                for (j in i + 1 until laidOut.size) {
                    val (firstText, first) = laidOut[i]
                    val (secondText, second) = laidOut[j]
                    // An empty editable field is a full-size semantics node; its
                    // placeholder/label is a child and would look like an overlap.
                    if (firstText.isBlank() || secondText.isBlank()) continue
                    val overlapWidth = minOf(first.right, second.right) - maxOf(first.left, second.left)
                    val overlapHeight = minOf(first.bottom, second.bottom) - maxOf(first.top, second.top)
                    if (overlapWidth > 1f && overlapHeight > 1f) {
                        failures += "${next.style.id}/${next.locale}: texts overlap: " +
                            "“$firstText” $first and “$secondText” $second"
                    }
                }
            }
        }
        if (failures.isNotEmpty()) {
            throw AssertionError("$tag text problems:\n" + failures.take(40).joinToString("\n"))
        }
    }

    private fun catalog() = AppContainer(RuntimeEnvironment.getApplication()).catalog

    private fun baseState(localized: Context) = ToolkitUiState(
        catalog = catalog(),
        shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        writeSettingsGranted = true,
        packagesLoaded = true,
        snapshot = DeviceSnapshot(
            model = "V2547A",
            brand = "vivo",
            manufacturer = "vivo",
            androidRelease = "15",
            sdk = 35,
            originOsVersion = "6.0",
            density = 460,
            resolution = "1260x2800",
            peakRefreshRate = "144.0",
            batteryPercent = 85,
            charging = false,
            storageFreeBytes = 51L * 1024 * 1024 * 1024,
            storageTotalBytes = 128L * 1024 * 1024 * 1024,
            ramFreeBytes = 3_670_016_000,
            ramTotalBytes = 8_589_934_592,
        ),
    )

    @Test
    fun about() = audit("about") {
        AboutScreen(
            onOpenUrl = {},
            facts = AboutFacts(
                versionName = "1.32.0",
                versionCode = 54,
                certificateSha256 = "DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:" +
                    "94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D",
                apkSha256 = "c91ab0224b01b80bab05b6d7aa6e4fe4e1a44d1645828e542483a4fbe71d6c4b",
            ),
        )
    }

    @Test
    fun dashboard() = audit("dashboard") { localized ->
        DashboardScreen(
            state = baseState(localized),
            viewModel = mock(ToolkitViewModel::class.java),
            onNavigate = {},
            onOpenUrl = {},
            onRequestOverlayAccess = {},
            onRequestUsageAccess = {},
            onOpenHelp = {},
        )
    }

    private fun settingsAudit(name: String, pane: String? = null) = audit(name) { localized ->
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
        CompositionLocalProvider(
            LocalOnBackPressedDispatcherOwner provides backOwner,
            LocalActivityResultRegistryOwner provides resultOwner,
            LocalLifecycleOwner provides lifecycleOwner,
        ) {
            SettingsScreen(
                state = baseState(localized),
                viewModel = mock(ToolkitViewModel::class.java),
                prefs = Prefs(localized),
                onOpenUrl = {},
                onNavigate = {},
                onRequestOverlayAccess = {},
                onRequestUsageAccess = {},
                permissions = dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState(false, false),
                initialPane = pane,
            )
        }
    }

    @Test
    fun settings() = settingsAudit("settings")

    @Test
    fun settingsAppearance() = settingsAudit("settings-appearance", "APPEARANCE")

    @Test
    fun settingsAccess() = settingsAudit("settings-access", "ACCESS")

    @Test
    fun settingsBehaviour() = settingsAudit("settings-behaviour", "BEHAVIOUR")

    @Test
    fun settingsLanguage() = settingsAudit("settings-language", "LANGUAGE")

    @Test
    fun settingsTools() = settingsAudit("settings-tools", "TOOLS")

    @Test
    fun settingsMaintenance() = settingsAudit("settings-maintenance", "MAINTENANCE")

    @Test
    fun awesome() = audit("awesome") { localized ->
        AwesomeScreen(
            state = baseState(localized),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenUrl = {},
        )
    }

    @Test
    fun console() = audit("console") { localized ->
        ConsoleScreen(
            state = baseState(localized).copy(
                console = listOf(
                    ConsoleRun(
                        command = "settings get system peak_refresh_rate",
                        stdout = "144.0",
                        exitCode = 0,
                        durationMs = 12,
                        atMillis = 1_766_000_000_000,
                    ),
                    ConsoleRun(
                        command = "pm disable-user --user 0 com.vivo.browser",
                        stderr = "java.lang.SecurityException: Shell does not have permission",
                        exitCode = 255,
                        durationMs = 84,
                        atMillis = 1_766_000_060_000,
                    ),
                ),
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenUrl = {},
            onOpenHelp = {},
        )
    }

    @Test
    fun debloat() = audit("debloat") { localized ->
        DebloatScreen(
            state = baseState(localized),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenHelp = {},
        )
    }

    @Test
    fun tweaks() = audit("tweaks") { localized ->
        TweaksScreen(
            state = baseState(localized),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenHelp = {},
        )
    }

    @Test
    fun journal() = audit("journal") { localized ->
        JournalScreen(
            state = baseState(localized).copy(
                history = listOf(
                    Modification(
                        "1", "afficher-appuis", "Afficher les appuis", ModificationKind.APPLY,
                        "2026-12-14T20:41:03", "0", "1",
                    ),
                    Modification(
                        "2", "couleurs-vives", "Couleurs vives", ModificationKind.REVERT,
                        "2026-12-14T20:35:12", "1", "0",
                    ),
                ),
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenTweaks = {},
        )
    }

    @Test
    fun help() = audit("help") { localized ->
        HelpScreen(
            state = baseState(localized),
            viewModel = mock(ToolkitViewModel::class.java),
            onOpenUrl = {},
            onBack = {},
        )
    }

    @Test
    fun firstSteps() = audit("firststeps") {
        FirstStepsScreen(
            progress = FirstStepsProgress(
                helperReady = true,
                permissionReady = false,
                firstTweakApplied = false,
            ),
            onOpenHelp = {},
            onRetryHelper = {},
            onRequestSettings = {},
            onOpenTweaks = {},
            onClose = {},
        )
    }

    @Test
    fun refresh() = audit("refresh") { localized ->
        RefreshScreen(
            state = baseState(localized).copy(
                currentRefreshRate = 120f,
                supportedRates = listOf(60f, 120f, 144f),
                defaultRefreshRate = 144,
                frameLockHz = 144,
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onRequestUsageAccess = {},
            onOpenHelp = {},
        )
    }

    @Test
    fun profiles() = audit("profiles") { localized ->
        ProfileFilesScreen(
            state = baseState(localized),
            viewModel = mock(ToolkitViewModel::class.java),
            onBack = {},
            onOpenHelp = {},
        )
    }

    @Test
    fun emergency() = audit("emergency") { localized ->
        EmergencyRollbackScreen(
            state = baseState(localized).copy(
                journal = listOf(
                    JournalEntry(
                        tweakId = "show-touches",
                        name = "Afficher les appuis",
                        appliedAt = "2026-12-14T20:41:03",
                        inverse = listOf(
                            Action(
                                "settings_put",
                                mapOf(
                                    "ns" to "system",
                                    "key" to "show_touches",
                                    "value" to "0",
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            viewModel = mock(ToolkitViewModel::class.java),
            onBack = {},
            onOpenHelp = {},
        )
    }

    @Test
    fun originIsland() = audit("originisland") {
        OriginIslandScreen()
    }

    @Test
    fun diagnostic() = audit("diagnostic") {
        DiagnosticScreen(
            status = DiagnosticStatus(
                helper = ShizukuState(binderAlive = true, permissionGranted = true),
                helperVersion = 13,
                helperUid = 2000,
                appVersion = "1.32.0",
                appVersionCode = 54,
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
    }

}
