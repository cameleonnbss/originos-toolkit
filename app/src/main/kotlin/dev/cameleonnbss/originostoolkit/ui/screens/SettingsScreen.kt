package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.BuildConfig
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AboutDiagnosticReader
import dev.cameleonnbss.originostoolkit.core.AboutFacts
import dev.cameleonnbss.originostoolkit.core.AboutFactsReader
import dev.cameleonnbss.originostoolkit.core.AboutInfo
import dev.cameleonnbss.originostoolkit.core.AnimationScale
import dev.cameleonnbss.originostoolkit.core.AppLanguage
import dev.cameleonnbss.originostoolkit.core.AppTheme
import dev.cameleonnbss.originostoolkit.core.ConfigShare
import dev.cameleonnbss.originostoolkit.core.DarkSchedule
import dev.cameleonnbss.originostoolkit.core.LauncherIcon
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.UpdateChecker
import dev.cameleonnbss.originostoolkit.ui.AppRoutes
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.BrandLockup
import dev.cameleonnbss.originostoolkit.ui.components.CapabilityCard
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.theme.BrandSweep
import dev.cameleonnbss.originostoolkit.ui.theme.G2CornerShape
import dev.cameleonnbss.originostoolkit.ui.theme.stateColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The permission grants the Settings screen reports on. */
data class PermissionsState(val overlay: Boolean, val usage: Boolean)

/**
 * One page of Settings.
 *
 * Settings used to be a single long scroll: permissions, language, animation
 * speed, experimental toggles and the whole revert journal, all stacked, with
 * no shape to it. It is now a small index — Appearance, Access, Behaviour,
 * Language, Tools, Maintenance, About — and each entry opens one page. That is
 * the same structure the system Settings app uses, and it is what makes "where
 * do I change the icon?" answerable without reading five hundred words of
 * caption.
 */
private enum class Pane { ROOT, APPEARANCE, ACCESS, BEHAVIOUR, LANGUAGE, TOOLS, MAINTENANCE }

/** What the icon picker last reported, kept as data so it can be translated. */
private data class IconOutcome(val icon: LauncherIcon, val ok: Boolean)

@Composable
fun SettingsScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    prefs: Prefs,
    onOpenUrl: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onRequestOverlayAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    permissions: PermissionsState,
    initialPane: String? = null,
    onOpenFirstSteps: () -> Unit = {},
) {
    // Saved across the activity recreation that a look change performs. Without
    // this, choosing a look from Appearance landed the user back on the Settings
    // index and the back route no longer matched where they were.
    var pane by rememberSaveable {
        mutableStateOf(
            Pane.entries.firstOrNull { it.name.equals(initialPane, ignoreCase = true) } ?: Pane.ROOT,
        )
    }
    var iconOutcomeId by rememberSaveable { mutableStateOf<String?>(null) }
    var iconOutcomeOk by rememberSaveable { mutableStateOf(false) }
    val iconOutcome = iconOutcomeId?.let { IconOutcome(LauncherIcon.fromId(it), iconOutcomeOk) }

    val context = LocalContext.current

    // System back should close the page, not the app. Without this, opening
    // Appearance and pressing back would leave Settings entirely.
    BackHandler(enabled = pane != Pane.ROOT) { pane = Pane.ROOT }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (pane != Pane.ROOT) {
            TextButton(
                onClick = { pane = Pane.ROOT },
                modifier = Modifier.padding(start = 0.dp),
            ) {
                Text(stringResource(R.string.prefs_back), style = MaterialTheme.typography.labelLarge)
            }
        }

        when (pane) {
            Pane.ROOT -> SettingsIndex(
                state = state,
                prefs = prefs,
                onOpen = { pane = it },
                onNavigate = onNavigate,
                onRetryShizuku = { viewModel.retryShizuku() },
                onOpenFirstSteps = onOpenFirstSteps,
            )

            Pane.APPEARANCE -> AppearancePane(
                state = state,
                viewModel = viewModel,
                prefs = prefs,
                iconOutcome = iconOutcome,
                onIconPicked = { icon ->
                    val ok = LauncherIcon.apply(context, prefs, icon)
                    iconOutcomeId = icon.id
                    iconOutcomeOk = ok
                },
            )

            Pane.ACCESS -> AccessPane(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onRequestOverlayAccess = onRequestOverlayAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onOpenUrl = onOpenUrl,
                onNavigate = onNavigate,
            )

            Pane.BEHAVIOUR -> BehaviourPane(state, viewModel, onNavigate)

            Pane.LANGUAGE -> LanguagePane(prefs)

            Pane.TOOLS -> if (state.advancedMode) {
                ToolsPane(state, viewModel, onNavigate, context, onOpenUrl)
            } else {
                // Reachable only from the index row, but the route should still
                // be sane if the switch is turned off on another page.
                SectionGroup(title = stringResource(R.string.prefs_row_advanced)) {
                    Column(Modifier.padding(16.dp)) {
                        EmptyHint(stringResource(R.string.prefs_advanced_off))
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { pane = Pane.BEHAVIOUR }) {
                            Text(stringResource(R.string.prefs_open_behaviour))
                        }
                    }
                }
            }

            Pane.MAINTENANCE -> MaintenancePane(
                state = state,
                viewModel = viewModel,
                onRevertAll = { onNavigate("emergency") },
                onPanic = { onNavigate("emergency") },
                onOpenHelp = { onNavigate("help") },
                onOpenJournal = { onNavigate("journal") },
                onOpenDiagnostic = { onNavigate("diagnostic") },
            )

        }

        Spacer(Modifier.height(8.dp))
    }

}

// ---------------------------------------------------------------------------
// Localised names for the enums the look and icon pickers walk through
// ---------------------------------------------------------------------------

@Composable
private fun styleLabel(style: ThemeStyle): String = stringResource(
    when (style) {
        ThemeStyle.ORIGIN -> R.string.prefs_style_origin
        ThemeStyle.EXPRESSIVE -> R.string.prefs_style_expressive
        ThemeStyle.GLASS -> R.string.prefs_style_glass
    },
)

@Composable
private fun styleBlurb(style: ThemeStyle): String = stringResource(
    when (style) {
        ThemeStyle.ORIGIN -> R.string.prefs_style_origin_desc
        ThemeStyle.EXPRESSIVE -> R.string.prefs_style_expressive_desc
        ThemeStyle.GLASS -> R.string.prefs_style_glass_desc
    },
)

@Composable
private fun modeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.prefs_mode_system
        ThemeMode.LIGHT -> R.string.prefs_mode_light
        ThemeMode.DARK -> R.string.prefs_mode_dark
    },
)

@Composable
private fun iconLabel(icon: LauncherIcon): String = stringResource(
    when (icon) {
        LauncherIcon.GAUGE -> R.string.prefs_icon_gauge
        LauncherIcon.PRISM -> R.string.prefs_icon_prism
        LauncherIcon.HAIRLINE -> R.string.prefs_icon_hairline
    },
)

@Composable
private fun iconBlurb(icon: LauncherIcon): String = stringResource(
    when (icon) {
        LauncherIcon.GAUGE -> R.string.prefs_icon_gauge_desc
        LauncherIcon.PRISM -> R.string.prefs_icon_prism_desc
        LauncherIcon.HAIRLINE -> R.string.prefs_icon_hairline_desc
    },
)

@Composable
private fun animationLabel(scale: Float): String = if (scale <= 0f) {
    stringResource(R.string.prefs_anim_off)
} else {
    stringResource(R.string.prefs_anim_value, AnimationScale.format(scale))
}

@Composable
private fun animationDescription(scale: Float): String = stringResource(
    when {
        scale <= 0f -> R.string.prefs_anim_desc_off
        scale < 1f -> R.string.prefs_anim_desc_fast
        scale > 1f -> R.string.prefs_anim_desc_slow
        else -> R.string.prefs_anim_desc_default
    },
)

// ---------------------------------------------------------------------------
// Index
// ---------------------------------------------------------------------------

@Composable
private fun SettingsIndex(
    state: ToolkitUiState,
    prefs: Prefs,
    onOpen: (Pane) -> Unit,
    onNavigate: (String) -> Unit,
    onRetryShizuku: () -> Unit,
    onOpenFirstSteps: () -> Unit = {},
) {
    val context = LocalContext.current
    val currentStyle = ThemeStyle.fromId(prefs.themeStyle)
    // What this phone allows, before anything that depends on it. The old page
    // opened on a theme picker and only mentioned access two rows down; a user
    // without Shizuku had to scroll to find out why half the app refused.
    CapabilityCard(state = state, onOpenHelp = { onNavigate("help") })
    ShizukuEmptyState(
        state = state,
        onRetry = onRetryShizuku,
        onOpenHelp = { onNavigate("help") },
    )

    // The three looks, at the top of Settings rather than one screen deeper.
    // A vertical preview row still explains each one under Appearance; this is
    // the direct selector people look for, and it is where the choice is made.
    SectionGroup(
        title = stringResource(R.string.prefs_group_theme_quick),
        caption = stringResource(R.string.prefs_group_theme_quick_caption),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            PillRow(
                options = ThemeStyle.values().map { style -> style.id to styleLabel(style) },
                selected = currentStyle.id,
                onSelect = { id ->
                    val next = ThemeStyle.fromId(id)
                    if (next != currentStyle) AppTheme.apply(context, prefs, style = next)
                },
                allLabel = "",
            )
        }
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_app),
        caption = stringResource(R.string.prefs_group_app_caption),
    ) {
        SettingsEntry(
            title = stringResource(R.string.prefs_entry_appearance),
            description = stringResource(R.string.prefs_entry_appearance_desc),
            icon = Icons.Filled.Palette,
            tint = BrandSweep[3],
            onClick = { onOpen(Pane.APPEARANCE) },
        )
        SettingsEntry(
            title = stringResource(R.string.prefs_entry_access),
            description = accessSummary(state),
            icon = Icons.Filled.Lock,
            tint = BrandSweep[1],
            onClick = { onOpen(Pane.ACCESS) },
        )
        SettingsEntry(
            title = stringResource(R.string.prefs_entry_behaviour),
            description = stringResource(R.string.prefs_entry_behaviour_desc),
            icon = Icons.Filled.Tune,
            tint = BrandSweep[0],
            onClick = { onOpen(Pane.BEHAVIOUR) },
        )
        SettingsEntry(
            title = stringResource(R.string.prefs_entry_language),
            description = stringResource(R.string.prefs_entry_language_desc),
            icon = Icons.Filled.Translate,
            tint = BrandSweep[5],
            onClick = { onOpen(Pane.LANGUAGE) },
        )
        // The console is an engineering surface: off by default so the index is
        // short, one switch away in Behaviour for anyone who wants it.
        if (state.advancedMode) {
            SettingsEntry(
                title = stringResource(R.string.prefs_entry_tools),
                description = stringResource(R.string.prefs_entry_tools_desc),
                icon = Icons.Filled.Terminal,
                tint = BrandSweep[4],
                onClick = { onOpen(Pane.TOOLS) },
            )
        }
        SettingsEntry(
            title = stringResource(R.string.prefs_entry_maintenance),
            description = stringResource(
                R.string.prefs_entry_maintenance_desc,
                state.journal.size,
            ),
            icon = Icons.Filled.History,
            tint = BrandSweep[2],
            onClick = { onOpen(Pane.MAINTENANCE) },
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_entry_about),
            description = stringResource(
                R.string.prefs_entry_about_desc,
                BuildConfig.VERSION_NAME,
            ),
            leading = { RowIcon(Icons.Filled.Info, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailing = { Chevron() },
            onClick = { onNavigate(AppRoutes.ABOUT) },
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_shortcuts),
        caption = stringResource(R.string.prefs_group_shortcuts_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.firststeps_review_title),
            description = stringResource(R.string.firststeps_review_desc),
            leading = { RowIcon(Icons.Filled.Check) },
            trailing = { Chevron() },
            onClick = onOpenFirstSteps,
        )
        GroupRow(
            title = stringResource(R.string.prefs_shortcut_refresh),
            description = stringResource(R.string.prefs_shortcut_refresh_desc),
            leading = { RowIcon(Icons.Filled.Speed) },
            trailing = { Chevron() },
            onClick = { onNavigate("refresh") },
        )
        GroupRow(
            title = stringResource(R.string.prefs_shortcut_journal),
            description = stringResource(R.string.prefs_shortcut_journal_desc),
            leading = { RowIcon(Icons.Filled.History) },
            trailing = { Chevron() },
            onClick = { onNavigate("journal") },
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_shortcut_discover),
            description = stringResource(R.string.prefs_shortcut_discover_desc),
            leading = { RowIcon(Icons.Filled.DeveloperMode) },
            trailing = { Chevron() },
            onClick = { onNavigate("awesome") },
        )
    }
}

@Composable
private fun SettingsEntry(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    GroupRow(
        title = title,
        description = description,
        leading = { RowIcon(icon, tint = tint) },
        trailing = { Chevron() },
        onClick = onClick,
    )
}

@Composable
private fun Chevron() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun accessSummary(state: ToolkitUiState): String = stringResource(
    when {
        state.shizuku.ready && state.writeSettingsGranted -> R.string.prefs_access_both
        state.shizuku.ready -> R.string.prefs_access_shell_only
        state.writeSettingsGranted -> R.string.prefs_access_settings_only
        else -> R.string.prefs_access_none
    },
)

// ---------------------------------------------------------------------------
// Appearance
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearancePane(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    prefs: Prefs,
    iconOutcome: IconOutcome?,
    onIconPicked: (LauncherIcon) -> Unit,
) {
    val context = LocalContext.current
    val style = ThemeStyle.fromId(prefs.themeStyle)
    val mode = ThemeMode.fromId(prefs.themeMode)
    val icon = LauncherIcon.fromId(prefs.iconStyle)

    LookSelectorSection(
        selected = style,
        onSelect = { option ->
            if (option != style) AppTheme.apply(context, prefs, style = option)
        },
    )

    SectionGroup(
        title = stringResource(R.string.prefs_group_mode),
        caption = stringResource(R.string.prefs_group_mode_caption),
    ) {
        Column(Modifier.padding(16.dp)) {
            PillRow(
                options = listOf(
                    ThemeMode.SYSTEM.id to modeLabel(ThemeMode.SYSTEM),
                    ThemeMode.LIGHT.id to modeLabel(ThemeMode.LIGHT),
                    ThemeMode.DARK.id to modeLabel(ThemeMode.DARK),
                ),
                selected = mode.id,
                onSelect = { id ->
                    val next = ThemeMode.fromId(id)
                    if (next != mode) AppTheme.apply(context, prefs, mode = next)
                },
                allLabel = "",
            )
        }
    }

    var highContrast by remember { mutableStateOf(prefs.highContrast) }
    SectionGroup(
        title = stringResource(R.string.prefs_group_legibility),
        caption = stringResource(R.string.prefs_group_legibility_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.prefs_high_contrast),
            description = stringResource(R.string.prefs_high_contrast_desc),
            leading = { RowIcon(Icons.Filled.Contrast) },
            trailing = {
                val label = stringResource(R.string.prefs_high_contrast)
                Switch(
                    checked = highContrast,
                    onCheckedChange = { checked ->
                        highContrast = checked
                        prefs.highContrast = checked
                        AppTheme.apply(context, prefs)
                    },
                    modifier = Modifier
                        .testTag("prefs.high_contrast")
                        .semantics { contentDescription = label },
                )
            },
        )
    }

    var darkAuto by remember { mutableStateOf(prefs.darkScheduleEnabled) }
    // The two time fields are a draft until Apply: a rotation or a look
    // change must not throw the typed times away or hide their error.
    var darkStart by rememberSaveable { mutableStateOf(DarkSchedule.format(prefs.darkScheduleStart)) }
    var darkEnd by rememberSaveable { mutableStateOf(DarkSchedule.format(prefs.darkScheduleEnd)) }
    var darkError by rememberSaveable { mutableStateOf(false) }

    SectionGroup(
        title = stringResource(R.string.prefs_group_schedule),
        caption = stringResource(R.string.prefs_group_schedule_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.prefs_dark_schedule),
            description = stringResource(
                R.string.prefs_dark_schedule_desc,
                DarkSchedule.format(prefs.darkScheduleStart),
                DarkSchedule.format(prefs.darkScheduleEnd),
            ),
            leading = { RowIcon(Icons.Filled.DarkMode) },
            trailing = {
                val scheduleLabel = stringResource(R.string.prefs_dark_schedule)
                Switch(
                    checked = darkAuto,
                    onCheckedChange = { checked ->
                        darkAuto = checked
                        prefs.darkScheduleEnabled = checked
                        AppTheme.apply(context, prefs)
                    },
                    modifier = Modifier.semantics { contentDescription = scheduleLabel },
                )
            },
            content = {
                // Two stacked labelled fields instead of a floating label in a
                // half-width box: at 200 % text the floating label used to sit
                // on top of the time value in every theme and language.
                val startLabel = stringResource(R.string.prefs_dark_start)
                val endLabel = stringResource(R.string.prefs_dark_end)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        startLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = darkStart,
                        onValueChange = { darkStart = it; darkError = false },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions.Default,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prefs.dark.start")
                            .semantics { contentDescription = startLabel },
                    )
                    Text(
                        endLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = darkEnd,
                        onValueChange = { darkEnd = it; darkError = false },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions.Default,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prefs.dark.end")
                            .semantics { contentDescription = endLabel },
                    )
                }
                if (darkError) {
                    Text(
                        stringResource(R.string.prefs_dark_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val start = DarkSchedule.parse(darkStart)
                        val end = DarkSchedule.parse(darkEnd)
                        if (start == null || end == null) {
                            darkError = true
                        } else {
                            prefs.darkScheduleStart = start
                            prefs.darkScheduleEnd = end
                            darkStart = DarkSchedule.format(start)
                            darkEnd = DarkSchedule.format(end)
                            AppTheme.apply(context, prefs)
                        }
                    },
                    enabled = darkAuto,
                    modifier = Modifier.testTag("prefs.dark.apply"),
                ) { Text(stringResource(R.string.prefs_dark_apply)) }
            },
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_icon),
        caption = stringResource(R.string.prefs_group_icon_caption),
    ) {
        Column(Modifier.padding(16.dp)) {
            // The real icons, not three words. A launcher icon is a picture; a
            // picker that only names it is asking the user to imagine the result.
            Row(
                Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LauncherIcon.values().forEach { option ->
                    val chosen = option == icon
                    val optionLabel = iconLabel(option)
                    val optionBlurb = iconBlurb(option)
                    Column(
                        Modifier
                            .weight(1f)
                            .selectable(
                                selected = chosen,
                                role = Role.RadioButton,
                                onClick = { onIconPicked(option) },
                            )
                            .testTag("prefs.icon.${option.id}")
                            .semantics {
                                contentDescription = "$optionLabel. $optionBlurb"
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = if (chosen) 2.dp else 1.dp,
                                    color = if (chosen) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                ),
                        ) {
                            Image(
                                painterResource(iconBackground(option)),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                            Image(
                                painterResource(iconForeground(option)),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            iconLabel(option),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (chosen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                iconBlurb(icon),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            iconOutcome?.let { outcome ->
                Spacer(Modifier.height(6.dp))
                Text(
                    if (outcome.ok) {
                        stringResource(R.string.prefs_icon_applied, iconLabel(outcome.icon))
                    } else {
                        stringResource(R.string.prefs_icon_refused)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    // Android keeps these three scales seven taps deep in developer options, and
    // OriginOS surfaces them nowhere else. Writing them here goes through the
    // same probe-then-journal path as every other change, so "reset" restores
    // what the phone actually had instead of a guessed 1×.
    SectionGroup(
        title = stringResource(R.string.prefs_group_animation),
        caption = stringResource(R.string.prefs_group_animation_caption),
    ) {
        var scale by remember(state.animationScale) {
            mutableStateOf(state.animationScale ?: 1f)
        }
        val current = state.animationScale
        GroupRowLast(
            title = stringResource(R.string.prefs_animation_row),
            description = animationDescription(scale),
            leading = { RowIcon(Icons.Filled.Speed) },
            trailing = {
                Text(
                    animationLabel(scale),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.shizuku.ready) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            content = {
                Slider(
                    value = scale,
                    onValueChange = { scale = it },
                    valueRange = 0f..AnimationScale.MAX,
                    steps = AnimationScale.CHOICES.size - 2,
                    enabled = state.shizuku.ready,
                )
                Text(
                    when {
                        !state.shizuku.ready -> stringResource(R.string.prefs_animation_need_shizuku)
                        current == null -> stringResource(R.string.prefs_animation_unreported)
                        else -> stringResource(
                            R.string.prefs_animation_now,
                            animationLabel(current),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.setAnimationScale(scale) },
                        enabled = state.shizuku.ready,
                    ) { Text(stringResource(R.string.action_apply)) }
                    OutlinedButton(
                        onClick = {
                            scale = 1f
                            viewModel.setAnimationScale(1f)
                        },
                        enabled = state.shizuku.ready,
                    ) { Text(stringResource(R.string.prefs_animation_reset)) }
                }
            },
        )
    }
}

/**
 * The three looks, exactly as Settings renders them.
 *
 * Extracted rather than inlined so the screenshot proof and the TalkBack order
 * test mount the real control, not a copy of it that can drift.
 */
@Composable
internal fun LookSelectorSection(
    selected: ThemeStyle,
    onSelect: (ThemeStyle) -> Unit,
) {
    SectionGroup(
        title = stringResource(R.string.prefs_group_look),
        caption = stringResource(R.string.prefs_group_look_caption),
    ) {
        Column(
            Modifier
                .selectableGroup()
                .testTag("look.picker"),
        ) {
            ThemeStyle.values().forEachIndexed { index, option ->
                ThemeOptionRow(
                    style = option,
                    selected = option == selected,
                    divider = index != ThemeStyle.values().lastIndex,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

/** One row of the look picker: a colour swatch, the name, and the promise. */
@Composable
private fun ThemeOptionRow(
    style: ThemeStyle,
    selected: Boolean,
    divider: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .testTag("look.option." + style.id)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemeSwatch(style)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                styleLabel(style),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                styleBlurb(style),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
    if (divider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
    }
}

/** The adaptive-icon halves for one launcher icon, drawn as a preview. */
private fun iconBackground(icon: LauncherIcon): Int = when (icon) {
    LauncherIcon.GAUGE -> R.drawable.ic_launcher_background
    LauncherIcon.PRISM -> R.drawable.ic_launcher_glass_background
    LauncherIcon.HAIRLINE -> R.drawable.ic_launcher_minimal_background
}

private fun iconForeground(icon: LauncherIcon): Int = when (icon) {
    LauncherIcon.GAUGE -> R.drawable.ic_launcher_foreground
    LauncherIcon.PRISM -> R.drawable.ic_launcher_glass_foreground
    LauncherIcon.HAIRLINE -> R.drawable.ic_launcher_minimal_foreground
}

/**
 * A small plate in the style's own geometry and palette.
 *
 * Three dots of colour said which hues a look uses, not what it looks like. The
 * swatch is a miniature panel: a title bar, a caption line and a tonal pill, cut
 * with the corner that style actually uses. It is still a preview, not a render
 * of the screens, and it says so by being obviously a diagram.
 */
@Composable
private fun ThemeSwatch(style: ThemeStyle) {
    val fill = when (style) {
        ThemeStyle.ORIGIN -> Brush.linearGradient(listOf(Color(0xFFFCFDFE), Color(0xFFFCFDFE)))
        ThemeStyle.EXPRESSIVE ->
            Brush.linearGradient(listOf(Color(0xFFF2E8FF), Color(0xFFE7DEFF)))
        ThemeStyle.GLASS ->
            Brush.linearGradient(listOf(Color(0xFFEAF4FF), Color(0xFFE6D9FF)))
    }
    val ink = when (style) {
        ThemeStyle.ORIGIN -> Color(0xFF101418)
        ThemeStyle.EXPRESSIVE -> Color(0xFF1B1530)
        ThemeStyle.GLASS -> Color(0xFF0B1220)
    }
    val accent = when (style) {
        ThemeStyle.ORIGIN -> Color(0xFF0F5ED9)
        ThemeStyle.EXPRESSIVE -> Color(0xFF6236D9)
        ThemeStyle.GLASS -> Color(0xFF075FBF)
    }
    val edge = when (style) {
        ThemeStyle.ORIGIN -> Color(0xFFD7DEE7)
        ThemeStyle.EXPRESSIVE -> Color.Transparent
        ThemeStyle.GLASS -> Color.White
    }
    val shape = when (style) {
        ThemeStyle.ORIGIN -> G2CornerShape(11.dp)
        ThemeStyle.EXPRESSIVE -> RoundedCornerShape(15.dp)
        ThemeStyle.GLASS -> RoundedCornerShape(13.dp)
    }
    Box(
        Modifier
            // 46dp, not 42: the diagram's three lines and their 4dp gaps need
            // 45dp inside the padding. A fixed 42dp cut the bottom pill.
            .size(width = 64.dp, height = 46.dp)
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, edge, shape),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(0.72f)
                    .height(5.dp)
                    .background(accent, RoundedCornerShape(3.dp)),
            )
            Box(
                Modifier
                    .fillMaxWidth(0.52f)
                    .height(4.dp)
                    .background(ink.copy(alpha = 0.50f), RoundedCornerShape(2.dp)),
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .fillMaxWidth(0.42f)
                    .height(10.dp)
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(5.dp)),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Access
// ---------------------------------------------------------------------------

@Composable
private fun AccessPane(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    permissions: PermissionsState,
    onRequestOverlayAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onNavigate: (String) -> Unit,
) {
    SectionGroup(
        title = stringResource(R.string.prefs_group_special_access),
        caption = stringResource(R.string.prefs_group_special_access_caption),
    ) {
        PermissionRow(
            label = stringResource(R.string.prefs_perm_overlay),
            description = stringResource(R.string.prefs_perm_overlay_desc),
            granted = permissions.overlay,
            onGrant = onRequestOverlayAccess,
        )
        PermissionRow(
            label = stringResource(R.string.prefs_perm_usage),
            description = stringResource(R.string.prefs_perm_usage_desc),
            granted = permissions.usage,
            onGrant = onRequestUsageAccess,
            last = true,
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_command_access),
        caption = stringResource(R.string.prefs_group_command_access_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.prefs_row_modify_settings),
            description = stringResource(
                if (state.writeSettingsGranted) {
                    R.string.prefs_modify_settings_granted
                } else {
                    R.string.prefs_modify_settings_off
                },
            ),
            leading = { RowIcon(Icons.Filled.Tune) },
            trailing = {
                if (state.writeSettingsGranted) {
                    Badge(stringResource(R.string.prefs_badge_on), stateColor(true))
                } else {
                    TextButton(onClick = { viewModel.requestWriteSettings() }) {
                        Text(stringResource(R.string.prefs_action_grant))
                    }
                }
            },
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_row_shizuku),
            description = stringResource(
                when {
                    !state.shizuku.binderAlive -> R.string.prefs_shizuku_stopped
                    !state.shizuku.permissionGranted -> R.string.prefs_shizuku_unauthorised
                    else -> R.string.prefs_shizuku_ready
                },
            ),
            leading = { RowIcon(Icons.Filled.Build) },
            trailing = {
                when {
                    !state.shizuku.binderAlive ->
                        TextButton(onClick = { onNavigate("help") }) {
                            Text(stringResource(R.string.cap_action_setup))
                        }
                    !state.shizuku.permissionGranted ->
                        TextButton(onClick = { viewModel.requestShizukuPermission() }) {
                            Text(stringResource(R.string.prefs_action_grant))
                        }
                    else -> Badge(stringResource(R.string.prefs_badge_ready), stateColor(true))
                }
            },
        )
        // The helper is a second process Shizuku starts for us, and it can die
        // (or never call back) independently of Shizuku itself. Rather than send
        // the user to restart Shizuku, offer to rebuild it here.
        state.helperError?.let { reason ->
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                InlineLink(
                    text = stringResource(R.string.prefs_restart_helper),
                    onClick = { viewModel.retryHelper() },
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    description: String,
    granted: Boolean,
    onGrant: () -> Unit,
    last: Boolean = false,
) {
    val content: @Composable () -> Unit = {
        if (granted) {
            Badge(stringResource(R.string.prefs_badge_on), stateColor(true))
        } else {
            TextButton(onClick = onGrant) { Text(stringResource(R.string.prefs_action_grant)) }
        }
    }
    if (last) {
        GroupRowLast(
            title = label,
            description = description,
            leading = { RowIcon(if (granted) Icons.Filled.Lock else Icons.Filled.Block) },
            trailing = content,
        )
    } else {
        GroupRow(
            title = label,
            description = description,
            leading = { RowIcon(if (granted) Icons.Filled.Lock else Icons.Filled.Block) },
            trailing = content,
        )
    }
}

// ---------------------------------------------------------------------------
// Behaviour
// ---------------------------------------------------------------------------

@Composable
private fun BehaviourPane(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onNavigate: (String) -> Unit,
) {
    SectionGroup(
        title = stringResource(R.string.prefs_group_catalog),
        caption = stringResource(R.string.prefs_group_catalog_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.prefs_row_experimental),
            description = stringResource(R.string.prefs_row_experimental_desc),
            leading = { RowIcon(Icons.Filled.Tune) },
            trailing = {
                val label = stringResource(R.string.prefs_row_experimental)
                Switch(
                    checked = state.experimentalEnabled,
                    onCheckedChange = { viewModel.setExperimental(it) },
                    modifier = Modifier.semantics { contentDescription = label },
                )
            },
        )
        GroupRow(
            title = stringResource(R.string.prefs_row_verified),
            description = stringResource(R.string.prefs_row_verified_desc),
            leading = { RowIcon(Icons.Filled.Check) },
            trailing = {
                val label = stringResource(R.string.prefs_row_verified)
                Switch(
                    checked = state.verifiedOnly,
                    onCheckedChange = { viewModel.setVerifiedOnly(it) },
                    modifier = Modifier.semantics { contentDescription = label },
                )
            },
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_row_advanced),
            description = stringResource(R.string.prefs_row_advanced_desc),
            leading = { RowIcon(Icons.Filled.Terminal) },
            trailing = {
                val label = stringResource(R.string.prefs_row_advanced)
                Switch(
                    checked = state.advancedMode,
                    onCheckedChange = { viewModel.setAdvancedMode(it) },
                    modifier = Modifier.semantics { contentDescription = label },
                )
            },
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_widgets),
        caption = stringResource(R.string.prefs_group_widgets_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.prefs_row_refresh_tile),
            description = stringResource(R.string.prefs_row_refresh_tile_desc),
            leading = { RowIcon(Icons.Filled.Speed) },
            trailing = { Chevron() },
            onClick = { onNavigate("refresh") },
        )
    }
}

// ---------------------------------------------------------------------------
// Language
// ---------------------------------------------------------------------------

@Composable
private fun LanguagePane(prefs: Prefs) {
    val context = LocalContext.current
    // The chosen language is not part of the UI state, because a change restarts
    // the activity: holding it in the view model would only ever be read once.
    var language by remember { mutableStateOf(prefs.languageTag) }

    SectionGroup(
        title = stringResource(R.string.settings_language_title),
        caption = stringResource(R.string.settings_language_summary),
    ) {
        Column(Modifier.padding(16.dp)) {
            PillRow(
                options = AppLanguage.CHOICES,
                selected = language.ifBlank { null },
                onSelect = { tag ->
                    val next = tag ?: AppLanguage.SYSTEM
                    if (next != language) {
                        language = next
                        AppLanguage.apply(context, prefs, next)
                    }
                },
                allLabel = stringResource(R.string.settings_language_system),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Tools
// ---------------------------------------------------------------------------

@Composable
private fun ToolsPane(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onNavigate: (String) -> Unit,
    context: android.content.Context,
    onOpenUrl: (String) -> Unit,
) {
    SectionGroup(
        title = stringResource(R.string.prefs_group_console),
        caption = stringResource(R.string.prefs_group_console_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.prefs_row_open_console),
            description = stringResource(
                if (state.shizuku.ready) {
                    R.string.prefs_console_ready
                } else {
                    R.string.prefs_console_unready
                },
            ),
            leading = { RowIcon(Icons.Filled.Terminal) },
            trailing = { Chevron() },
            onClick = { onNavigate("console") },
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_android_screens),
        caption = stringResource(R.string.prefs_group_android_screens_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.prefs_row_dev_options),
            description = stringResource(R.string.prefs_row_dev_options_desc),
            leading = { RowIcon(Icons.Filled.DeveloperMode) },
            trailing = { Chevron() },
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_row_app_info),
            description = stringResource(R.string.prefs_row_app_info_desc),
            leading = { RowIcon(Icons.Filled.Info) },
            trailing = { Chevron() },
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", context.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
        )
    }

    SectionGroup(title = stringResource(R.string.prefs_group_docs)) {
        GroupRowLast(
            title = stringResource(R.string.prefs_row_docs),
            description = stringResource(R.string.prefs_row_docs_desc),
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = { Chevron() },
            onClick = {
                onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/tree/main/docs")
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Maintenance
// ---------------------------------------------------------------------------

@Composable
private fun MaintenancePane(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onRevertAll: () -> Unit,
    onPanic: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenDiagnostic: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // A file that is already in memory, waiting for the user to say yes.
    var pendingRestore by rememberSaveable { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching { viewModel.exportBackup() }.getOrNull()
        if (text == null) {
            viewModel.note(R.string.backup_export_failed)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val written = withContext(Dispatchers.IO) { writeBackupFile(context, uri, text) }
            viewModel.note(if (written) R.string.backup_export_ok else R.string.backup_export_failed)
        }
    }

    val diagnosticLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val report = runCatching { viewModel.diagnosticReport() }.getOrNull()
        if (report == null) {
            viewModel.note(R.string.diag_export_failed)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val written = withContext(Dispatchers.IO) { writeBackupFile(context, uri, report) }
            viewModel.note(if (written) R.string.diag_export_ok else R.string.diag_export_failed)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { readBackupFile(context, uri) }
            if (text == null) viewModel.note(R.string.backup_restore_read_failed) else pendingRestore = text
        }
    }

    SectionGroup(
        title = stringResource(R.string.backup_group_title),
        caption = stringResource(R.string.backup_group_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.backup_row_share),
            description = stringResource(R.string.backup_row_share_desc),
            leading = { RowIcon(Icons.Filled.Share) },
            trailing = {
                TextButton(
                    onClick = {
                        val text = runCatching { viewModel.exportBackup() }.getOrNull()
                        if (text == null) {
                            viewModel.note(R.string.backup_export_failed)
                        } else {
                            val shared = runCatching {
                                context.startActivity(
                                    Intent.createChooser(
                                        ConfigShare.shareIntent(context, text),
                                        context.getString(R.string.backup_share_chooser),
                                    ),
                                )
                            }.isSuccess
                            if (!shared) viewModel.note(R.string.backup_export_failed)
                        }
                    },
                ) { Text(stringResource(R.string.backup_action_share)) }
            },
        )
        GroupRow(
            title = stringResource(R.string.backup_row_export),
            description = stringResource(R.string.backup_row_export_desc),
            leading = { RowIcon(Icons.Filled.FileDownload) },
            trailing = {
                TextButton(
                    onClick = { exportLauncher.launch(suggestedBackupName(System.currentTimeMillis())) },
                ) { Text(stringResource(R.string.backup_action_export)) }
            },
        )
        GroupRowLast(
            title = stringResource(R.string.backup_row_restore),
            description = stringResource(R.string.backup_row_restore_desc),
            leading = { RowIcon(Icons.Filled.FileUpload) },
            trailing = {
                TextButton(onClick = { restoreLauncher.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.backup_action_restore))
                }
            },
        )
    }

    SectionGroup(
        title = stringResource(R.string.diag_group_title),
        caption = stringResource(R.string.diag_group_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.diag_open_title),
            description = stringResource(R.string.diag_open_desc),
            leading = { RowIcon(Icons.Filled.Build) },
            trailing = { Chevron() },
            onClick = onOpenDiagnostic,
        )
        GroupRow(
            title = stringResource(R.string.diag_row_export),
            description = stringResource(R.string.diag_row_export_desc),
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = {
                TextButton(
                    onClick = {
                        diagnosticLauncher.launch(suggestedDiagnosticName(System.currentTimeMillis()))
                    },
                ) { Text(stringResource(R.string.diag_action_export)) }
            },
        )
        GroupRowLast(
            title = stringResource(R.string.diag_row_report),
            description = stringResource(R.string.diag_row_report_desc),
            leading = { RowIcon(Icons.Filled.BugReport) },
            trailing = {
                TextButton(
                    onClick = {
                        val report = runCatching { viewModel.diagnosticReport() }.getOrNull()
                        val copied = report != null && copyDiagnosticReport(context, report)
                        viewModel.note(
                            if (copied) R.string.diag_copy_ok else R.string.diag_copy_failed,
                        )
                    },
                ) { Text(stringResource(R.string.action_copy)) }
            },
        )
    }

    SectionGroup(
        title = stringResource(R.string.journal_title),
        caption = stringResource(R.string.prefs_journal_caption),
    ) {
        if (state.journal.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                EmptyHint(stringResource(R.string.journal_empty))
            }
        } else {
            state.journal.forEachIndexed { index, entry ->
                val entryRunnable = state.catalog.tweaks
                    .firstOrNull { it.id == entry.tweakId }
                    ?.let { state.canRun(it) }
                    ?: false
                GroupRow(
                    title = entry.name,
                    description = "${entry.tweakId} · ${entry.appliedAt} · " +
                        "${entry.inverse.size} inverse op(s)",
                    divider = index != state.journal.lastIndex,
                    trailing = {
                        TextButton(
                            onClick = { viewModel.revertTweak(entry.tweakId) },
                            enabled = entryRunnable,
                        ) {
                            Text(stringResource(R.string.action_revert))
                        }
                    },
                )
            }
            Column(Modifier.padding(16.dp)) {
                Button(
                    onClick = onRevertAll,
                    enabled = state.canWrite,
                ) {
                    Text(stringResource(R.string.action_revert_all))
                }
            }
        }
    }

    if (pendingRestore != null) {
        ConfirmDialog(
            title = stringResource(R.string.backup_confirm_title),
            body = stringResource(R.string.backup_confirm_body),
            confirmLabel = stringResource(R.string.backup_action_restore),
            onConfirm = {
                val raw = pendingRestore
                pendingRestore = null
                if (raw != null) viewModel.restoreBackup(raw)
            },
            onDismiss = { pendingRestore = null },
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_journal),
        caption = stringResource(R.string.prefs_group_journal_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.journal_open),
            description = stringResource(R.string.journal_open_desc),
            leading = { RowIcon(Icons.Filled.History) },
            trailing = { Chevron() },
            onClick = onOpenJournal,
        )
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_last_resort),
        caption = stringResource(R.string.prefs_group_last_resort_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.panic_reset),
            description = stringResource(R.string.panic_reset_summary),
            leading = { RowIcon(Icons.Filled.Restore, tint = MaterialTheme.colorScheme.error) },
            trailing = {
                TextButton(
                    onClick = onPanic,
                    enabled = state.canWrite,
                ) {
                    Text(
                        stringResource(R.string.prefs_reset),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            content = if (state.canWrite) {
                null
            } else {
                {
                    Text(
                        stringResource(R.string.tweaks_hint_settings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    InlineLink(
                        text = stringResource(R.string.access_help_settings),
                        onClick = onOpenHelp,
                    )
                }
            },
        )
    }
}

// ---------------------------------------------------------------------------
// About
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutPane(
    onOpenUrl: (String) -> Unit,
    onOpenFirstSteps: () -> Unit = {},
    facts: AboutFacts? = null,
    diagnosticReport: (() -> String)? = null,
) {
    val context = LocalContext.current
    val resolved = remember(facts) { facts ?: AboutFactsReader.read(context) }
    SectionGroup(title = stringResource(R.string.prefs_group_build)) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandLockup()
            // Two badges in a plain Row were measured against the remaining
            // width of the first one. At 200 % text the channel badge was
            // squeezed to 110 px and ellipsised inside its own plate. A FlowRow
            // gives each badge the full card width and wraps the second one
            // below the first when the font is large.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Badge(
                    text = stringResource(R.string.about_version_badge, BuildConfig.VERSION_NAME),
                    color = MaterialTheme.colorScheme.primary,
                )
                Badge(
                    text = stringResource(
                        R.string.about_channel_badge,
                        stringResource(R.string.about_channel_beta),
                    ),
                    color = BrandSweep[3],
                )
            }
        }
    }

    SectionGroup(
        title = stringResource(R.string.prefs_group_version),
        caption = stringResource(R.string.prefs_group_version_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.prefs_row_version),
            trailing = { Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyMedium) },
        )
        GroupRow(
            title = stringResource(R.string.about_channel_label),
            trailing = {
                Text(
                    stringResource(R.string.about_channel_beta),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
        )
        GroupRow(
            title = stringResource(R.string.prefs_row_version_code),
            trailing = { Text(BuildConfig.VERSION_CODE.toString(), style = MaterialTheme.typography.bodyMedium) },
        )
        GroupRow(
            title = stringResource(R.string.prefs_row_package),
            // A package id is one long token. Putting it in the trailing slot
            // squeezed it into a 132 dp column and split it mid-name; a full
            // description line has room for all of it.
            description = BuildConfig.APPLICATION_ID,
        )
        GroupRow(
            title = stringResource(R.string.prefs_row_build_date),
            trailing = { Text(BuildConfig.BUILD_DATE, style = MaterialTheme.typography.bodyMedium) },
        )
        GroupRow(
            title = stringResource(R.string.prefs_row_release_notes),
            description = stringResource(R.string.prefs_row_release_notes_desc),
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = { Chevron() },
            onClick = {
                onOpenUrl(AboutInfo.releaseNotesUrl(BuildConfig.VERSION_NAME))
            },
        )
        GroupRow(
            title = stringResource(R.string.firststeps_about_title),
            description = stringResource(R.string.firststeps_about_desc),
            leading = { RowIcon(Icons.Filled.Check) },
            trailing = { Chevron() },
            onClick = onOpenFirstSteps,
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_row_licence),
            description = stringResource(R.string.prefs_row_licence_desc),
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = { Chevron() },
            onClick = {
                onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/blob/main/LICENSE")
            },
        )
    }

    SignatureSection(resolved)

    DiagnosticSection(diagnosticReport)

    UpdateSection(onOpenUrl)

    SectionGroup(title = stringResource(R.string.prefs_group_links)) {
        GroupRow(
            title = stringResource(R.string.prefs_row_source),
            description = "github.com/cameleonnbss/originos-toolkit",
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = { Chevron() },
            onClick = { onOpenUrl("https://github.com/cameleonnbss/originos-toolkit") },
        )
        GroupRowLast(
            title = stringResource(R.string.prefs_row_bug),
            description = stringResource(R.string.prefs_row_bug_desc),
            leading = { RowIcon(Icons.Filled.Info) },
            trailing = { Chevron() },
            onClick = { onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/issues/new") },
        )
    }
}

// ---------------------------------------------------------------------------
// Updates
// ---------------------------------------------------------------------------

/**
 * The manual update check. It is a button, not a background job: the app has no
 * other network call. This manual retry runs only after a tap; the Home banner
 * makes the same read once per launch. The row keeps the outcome on screen so
 * "no network" is a sentence, not a spinner that stops.
 */
@Composable
private fun UpdateSection(onOpenUrl: (String) -> Unit) {
    var checking by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<UpdateChecker.Outcome?>(null) }
    val scope = rememberCoroutineScope()

    SectionGroup(
        title = stringResource(R.string.update_group_title),
        caption = stringResource(R.string.update_group_caption),
    ) {
        GroupRowLast(
            title = stringResource(R.string.update_row_title),
            description = if (checking) {
                stringResource(R.string.update_checking)
            } else {
                when (val current = outcome) {
                    null -> stringResource(R.string.update_row_desc, BuildConfig.VERSION_NAME)
                    is UpdateChecker.Outcome.Available ->
                        stringResource(R.string.update_available, current.version)
                    UpdateChecker.Outcome.UpToDate ->
                        stringResource(R.string.update_uptodate, BuildConfig.VERSION_NAME)
                    UpdateChecker.Outcome.NoNetwork -> stringResource(R.string.update_no_network)
                    UpdateChecker.Outcome.Failed -> stringResource(R.string.update_failed)
                }
            },
            leading = { RowIcon(Icons.Filled.Refresh) },
            trailing = {
                when (val current = outcome) {
                    is UpdateChecker.Outcome.Available -> TextButton(
                        onClick = { onOpenUrl(current.url) },
                    ) { Text(stringResource(R.string.update_action_open)) }

                    else -> TextButton(
                        enabled = !checking,
                        onClick = {
                            checking = true
                            outcome = null
                            scope.launch {
                                outcome = UpdateChecker.check(BuildConfig.VERSION_NAME)
                                checking = false
                            }
                        },
                    ) {
                        Text(
                            stringResource(
                                if (checking) {
                                    R.string.update_checking
                                } else {
                                    R.string.update_action_check
                                },
                            ),
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun SignatureSection(facts: AboutFacts) {
    val context = LocalContext.current
    var copied by rememberSaveable(facts.apkSha256) { mutableStateOf(false) }
    val certificate = facts.certificateSha256
    val apkSha256 = facts.apkSha256
    SectionGroup(
        title = stringResource(R.string.prefs_group_signature),
        caption = stringResource(R.string.prefs_group_signature_caption),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AboutFactBlock(
                label = stringResource(R.string.prefs_row_certificate),
                value = certificate?.let(AboutInfo::fingerprintLines)
                    ?: stringResource(R.string.about_fact_unavailable),
                mono = certificate != null,
                tag = "about.fact.certificate",
            )
            AboutFactBlock(
                label = stringResource(R.string.prefs_row_apk_sha256),
                value = apkSha256?.let(AboutInfo::sha256Lines)
                    ?: stringResource(R.string.about_fact_unavailable),
                mono = apkSha256 != null,
                tag = "about.fact.apk.sha256",
            )
            if (apkSha256 != null) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                                ?: return@runCatching
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    context.getString(R.string.prefs_row_apk_sha256),
                                    apkSha256,
                                ),
                            )
                            copied = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about.copy.sha256"),
                ) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.about_sha_copy))
                }
                if (copied) {
                    Text(
                        stringResource(R.string.about_sha_copied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .testTag("about.sha.copied")
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutFactBlock(
    label: String,
    value: String,
    mono: Boolean,
    tag: String,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DiagnosticSection(report: (() -> String)?) {
    val context = LocalContext.current
    var copyResult by rememberSaveable { mutableStateOf<Boolean?>(null) }
    SectionGroup(
        title = stringResource(R.string.prefs_group_diagnostic),
        caption = stringResource(R.string.prefs_group_diagnostic_caption),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    copyResult = runCatching {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                            ?: return@runCatching false
                        val text = report?.invoke() ?: AboutDiagnosticReader.build(context)
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(
                                context.getString(R.string.prefs_group_diagnostic),
                                text,
                            ),
                        )
                        true
                    }.getOrDefault(false)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about.diagnostic.button"),
            ) {
                Icon(
                    Icons.Filled.BugReport,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.about_diag_copy))
            }
            copyResult?.let { ok ->
                Text(
                    stringResource(
                        if (ok) R.string.about_diag_copied else R.string.about_diag_failed,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .testTag("about.diagnostic.result")
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Backup files
// ---------------------------------------------------------------------------

/**
 * Largest file a restore will read. A full backup is a few kilobytes, so this
 * only stops a mis-picked video from being pulled into memory.
 */
private const val MAX_BACKUP_BYTES = 2 * 1024 * 1024

/** `originos-toolkit-backup-2026-12-11.json`, offered in the save dialog. */
private fun suggestedBackupName(now: Long): String {
    val stamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .format(java.util.Date(now))
    return "originos-toolkit-backup-$stamp.json"
}

/** `originos-diagnostics-20261213-1452.txt`, offered in the save dialog. */
private fun suggestedDiagnosticName(now: Long): String {
    val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
        .format(java.util.Date(now))
    return "originos-diagnostics-$stamp.txt"
}

/** Writes the backup through the document the user picked. */
internal fun writeBackupFile(context: android.content.Context, uri: Uri, text: String): Boolean =
    runCatching {
        context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
            output.write(text.toByteArray(Charsets.UTF_8))
            output.flush()
        } != null
    }.getOrDefault(false)

/** Copies the report, returning false instead of throwing into the click. */
private fun copyDiagnosticReport(context: android.content.Context, text: String): Boolean =
    runCatching {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
            ?: return@runCatching false
        clipboard.setPrimaryClip(
            ClipData.newPlainText(context.getString(R.string.diag_group_title), text),
        )
        true
    }.getOrDefault(false)

/** Reads at most [MAX_BACKUP_BYTES]; `null` means unreadable or too large. */
private fun readBackupFile(context: android.content.Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8192)
            val collected = java.io.ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_BACKUP_BYTES) return@use null
                collected.write(buffer, 0, read)
            }
            collected.toString("UTF-8")
        }
    }.getOrNull()
