package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.BuildConfig
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AnimationScale
import dev.cameleonnbss.originostoolkit.core.AppLanguage
import dev.cameleonnbss.originostoolkit.core.AppTheme
import dev.cameleonnbss.originostoolkit.core.LauncherIcon
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.BrandLockup
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.theme.BrandSweep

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
private enum class Pane(val title: String, val blurb: String) {
    ROOT("", ""),
    APPEARANCE("Appearance", "Theme, launcher icon and how fast the system animates."),
    ACCESS("Access", "The grants every command depends on."),
    BEHAVIOUR("Behaviour", "What the app is allowed to show and change."),
    LANGUAGE("Language", "The interface language."),
    TOOLS("Console & developer options", "Run a command, open Android's own screens."),
    MAINTENANCE("Maintenance", "The revert journal, and the panic button."),
    ABOUT("About", "Version, sources and licence."),
}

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
) {
    var pane by remember { mutableStateOf(Pane.ROOT) }
    var confirmPanic by remember { mutableStateOf(false) }
    var confirmRevertAll by remember { mutableStateOf(false) }
    var iconMessage by remember { mutableStateOf<String?>(null) }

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
                Text("‹ Settings", style = MaterialTheme.typography.labelLarge)
            }
        }

        when (pane) {
            Pane.ROOT -> SettingsIndex(
                state = state,
                onOpen = { pane = it },
                onNavigate = onNavigate,
            )

            Pane.APPEARANCE -> AppearancePane(
                state = state,
                viewModel = viewModel,
                prefs = prefs,
                iconMessage = iconMessage,
                onIconPicked = { icon ->
                    val ok = LauncherIcon.apply(context, prefs, icon)
                    iconMessage = if (ok) {
                        "Launcher icon set to ${icon.label.lowercase()}. Some launchers take a " +
                            "few seconds to redraw it."
                    } else {
                        "This device refused the component change, so the icon stays as it was."
                    }
                },
            )

            Pane.ACCESS -> AccessPane(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onRequestOverlayAccess = onRequestOverlayAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onOpenUrl = onOpenUrl,
            )

            Pane.BEHAVIOUR -> BehaviourPane(state, viewModel, onNavigate)

            Pane.LANGUAGE -> LanguagePane(prefs)

            Pane.TOOLS -> if (state.advancedMode) {
                ToolsPane(state, viewModel, onNavigate, context, onOpenUrl)
            } else {
                // Reachable only from the index row, but the route should still
                // be sane if the switch is turned off on another page.
                SectionGroup(title = "Advanced tools") {
                    Column(Modifier.padding(16.dp)) {
                        EmptyHint("Advanced tools are off. Turn them on in Behaviour.")
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { pane = Pane.BEHAVIOUR }) { Text("Open Behaviour") }
                    }
                }
            }

            Pane.MAINTENANCE -> MaintenancePane(
                state = state,
                viewModel = viewModel,
                onRevertAll = { confirmRevertAll = true },
                onPanic = { confirmPanic = true },
            )

            Pane.ABOUT -> AboutPane(onOpenUrl)
        }

        Spacer(Modifier.height(8.dp))
    }

    if (confirmPanic) {
        ConfirmDialog(
            title = stringResource(R.string.panic_reset),
            body = stringResource(R.string.panic_reset_summary),
            confirmLabel = "Reset",
            onConfirm = {
                confirmPanic = false
                viewModel.panicReset()
            },
            onDismiss = { confirmPanic = false },
        )
    }
    if (confirmRevertAll) {
        ConfirmDialog(
            title = stringResource(R.string.action_revert_all),
            body = "Every journaled change is undone in reverse order. Entries that cannot be " +
                "undone stay in the journal and are reported.",
            confirmLabel = stringResource(R.string.action_revert_all),
            onConfirm = {
                confirmRevertAll = false
                viewModel.revertAll()
            },
            onDismiss = { confirmRevertAll = false },
        )
    }
}

// ---------------------------------------------------------------------------
// Index
// ---------------------------------------------------------------------------

@Composable
private fun SettingsIndex(
    state: ToolkitUiState,
    onOpen: (Pane) -> Unit,
    onNavigate: (String) -> Unit,
) {
    SectionGroup(
        title = "App",
        caption = "Everything the toolkit can change about itself, and about the phone.",
    ) {
        SettingsEntry(
            title = "Appearance",
            description = "OriginOS, Expressive or Liquid Glass · launcher icon · animation speed.",
            icon = Icons.Filled.Palette,
            tint = BrandSweep[3],
            onClick = { onOpen(Pane.APPEARANCE) },
        )
        SettingsEntry(
            title = "Access",
            description = accessSummary(state),
            icon = Icons.Filled.Lock,
            tint = BrandSweep[1],
            onClick = { onOpen(Pane.ACCESS) },
        )
        SettingsEntry(
            title = "Behaviour",
            description = "Experimental tweaks, verified-only filter, home-screen components.",
            icon = Icons.Filled.Tune,
            tint = BrandSweep[0],
            onClick = { onOpen(Pane.BEHAVIOUR) },
        )
        SettingsEntry(
            title = "Language",
            description = "The interface language. System follows Android's own setting.",
            icon = Icons.Filled.Translate,
            tint = BrandSweep[5],
            onClick = { onOpen(Pane.LANGUAGE) },
        )
        // The console is an engineering surface: off by default so the index is
        // short, one switch away in Behaviour for anyone who wants it.
        if (state.advancedMode) {
            SettingsEntry(
                title = "Console & developer options",
                description = "Run a shell command without a PC, and open Android's hidden " +
                    "screens.",
                icon = Icons.Filled.Terminal,
                tint = BrandSweep[4],
                onClick = { onOpen(Pane.TOOLS) },
            )
        }
        SettingsEntry(
            title = "Maintenance",
            description = "${state.journal.size} journaled change(s) · panic reset.",
            icon = Icons.Filled.History,
            tint = BrandSweep[2],
            onClick = { onOpen(Pane.MAINTENANCE) },
        )
        GroupRowLast(
            title = "About",
            description = "Version ${BuildConfig.VERSION_NAME} · sources and licence.",
            leading = { RowIcon(Icons.Filled.Info, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailing = { Chevron() },
            onClick = { onOpen(Pane.ABOUT) },
        )
    }

    SectionGroup(
        title = "Shortcuts",
        caption = "The two screens people open most, one tap from here.",
    ) {
        GroupRow(
            title = "Refresh rate",
            description = "Per-app rates, the frame-rate lock and the watcher.",
            leading = { RowIcon(Icons.Filled.Speed) },
            trailing = { Chevron() },
            onClick = { onNavigate("refresh") },
        )
        GroupRowLast(
            title = "Discover",
            description = "The no-root index: debloaters, audio, firewalls, the Shizuku ecosystem.",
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

private fun accessSummary(state: ToolkitUiState): String = when {
    state.shizuku.ready && state.writeSettingsGranted -> "Shell user ready · settings grant on."
    state.shizuku.ready -> "Shell user ready. Settings grant is optional."
    state.writeSettingsGranted -> "Settings grant on. Shizuku off — shell tweaks are unavailable."
    else -> "Neither access route is open yet."
}

// ---------------------------------------------------------------------------
// Appearance
// ---------------------------------------------------------------------------

@Composable
private fun AppearancePane(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    prefs: Prefs,
    iconMessage: String?,
    onIconPicked: (LauncherIcon) -> Unit,
) {
    val context = LocalContext.current
    val style = ThemeStyle.fromId(prefs.themeStyle)
    val mode = ThemeMode.fromId(prefs.themeMode)
    val icon = LauncherIcon.fromId(prefs.iconStyle)

    SectionGroup(
        title = "Look",
        caption = "Each one changes the colours, the corners, the panels and the type together.",
    ) {
        ThemeStyle.values().forEachIndexed { index, option ->
            ThemeOptionRow(
                style = option,
                selected = option == style,
                divider = index != ThemeStyle.values().lastIndex,
                onClick = {
                    if (option != style) AppTheme.apply(context, prefs, style = option)
                },
            )
        }
    }

    SectionGroup(
        title = "Appearance mode",
        caption = "System follows Android's dark-mode switch.",
    ) {
        Column(Modifier.padding(16.dp)) {
            PillRow(
                options = ThemeMode.values().map { it.id to it.label },
                selected = mode.id,
                onSelect = { id ->
                    val next = ThemeMode.fromId(id)
                    if (next != mode) AppTheme.apply(context, prefs, mode = next)
                },
                allLabel = "",
            )
        }
    }

    SectionGroup(
        title = "Launcher icon",
        caption = "Three icons, switched without reinstalling. Your launcher may need a moment " +
            "to redraw the home screen.",
    ) {
        Column(Modifier.padding(16.dp)) {
            // The real icons, not three words. A launcher icon is a picture; a
            // picker that only names it is asking the user to imagine the result.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LauncherIcon.values().forEach { option ->
                    val chosen = option == icon
                    Column(
                        Modifier.weight(1f).clickable { onIconPicked(option) },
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
                            option.label,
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
                icon.blurb,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            iconMessage?.let { message ->
                Spacer(Modifier.height(6.dp))
                Text(
                    message,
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
        title = "Animation speed",
        caption = "Window, transition and animator scales at once. Needs Shizuku: they live in " +
            "the global settings namespace, which only the shell user may write.",
    ) {
        var scale by remember(state.animationScale) {
            mutableStateOf(state.animationScale ?: 1f)
        }
        val current = state.animationScale
        GroupRowLast(
            title = "UI animation scale",
            description = AnimationScale.describe(scale),
            leading = { RowIcon(Icons.Filled.Speed) },
            trailing = {
                Text(
                    AnimationScale.label(scale),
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
                        !state.shizuku.ready -> "Start Shizuku to apply a scale."
                        current == null -> "The device would not report its current scale."
                        else -> "Now ${AnimationScale.label(current)}."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.setAnimationScale(scale) },
                        enabled = state.shizuku.ready,
                    ) { Text("Apply") }
                    OutlinedButton(
                        onClick = {
                            scale = 1f
                            viewModel.setAnimationScale(1f)
                        },
                        enabled = state.shizuku.ready,
                    ) { Text("Reset to 1×") }
                }
            },
        )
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
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            swatches(style).forEach { colour ->
                Box(
                    Modifier
                        .size(16.dp)
                        .background(colour, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                style.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            Text(
                style.blurb,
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
        androidx.compose.material3.HorizontalDivider(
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

/** The three colours each look is recognised by, for the swatch. */
private fun swatches(style: ThemeStyle): List<Color> = when (style) {
    ThemeStyle.ORIGIN -> listOf(Color(0xFF0F1116), BrandSweep[1], BrandSweep[4])
    ThemeStyle.EXPRESSIVE -> listOf(Color(0xFF6236D9), BrandSweep[1], Color(0xFFFFD24B))
    ThemeStyle.GLASS -> listOf(Color(0xFF0A6CD6), Color(0xFF7CC4FF), Color(0xFFEAF1F9))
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
) {
    SectionGroup(
        title = "Special access",
        caption = "Two grants, both revocable from the system settings screen.",
    ) {
        PermissionRow(
            label = "Display over other apps",
            description = "Draws the frame-rate overlay on top of other apps.",
            granted = permissions.overlay,
            onGrant = onRequestOverlayAccess,
        )
        PermissionRow(
            label = "Usage access",
            description = "Tells the watcher which app is in front.",
            granted = permissions.usage,
            onGrant = onRequestUsageAccess,
            last = true,
        )
    }

    SectionGroup(
        title = "Command access",
        caption = "Two independent routes to the same commands. Either one is enough, and " +
            "neither needs root.",
    ) {
        GroupRow(
            title = "Modify system settings",
            description = if (state.writeSettingsGranted) {
                "Granted. Tweaks in the system namespace apply directly."
            } else {
                "No extra app, no computer. Enough for the system-namespace tweaks."
            },
            leading = { RowIcon(Icons.Filled.Tune) },
            trailing = {
                if (state.writeSettingsGranted) {
                    Badge("ON", Color(0xFF2E9E5B))
                } else {
                    TextButton(onClick = { viewModel.requestWriteSettings() }) { Text("Grant") }
                }
            },
        )
        GroupRowLast(
            title = "Shizuku",
            description = when {
                !state.shizuku.binderAlive ->
                    "Not running. The only route to the shell user with no computer."
                !state.shizuku.permissionGranted -> "Running, but this app is not authorised yet."
                else -> "Ready. Commands run as the shell user (uid 2000), like adb shell."
            },
            leading = { RowIcon(Icons.Filled.Build) },
            trailing = {
                when {
                    !state.shizuku.binderAlive ->
                        TextButton(
                            onClick = { onOpenUrl("https://shizuku.rikka.app/guide/setup/") },
                        ) { Text("Set up") }
                    !state.shizuku.permissionGranted ->
                        TextButton(onClick = { viewModel.requestShizukuPermission() }) {
                            Text("Grant")
                        }
                    else -> Badge("READY", Color(0xFF2E9E5B))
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
                TextButton(
                    onClick = { viewModel.retryHelper() },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) { Text("Restart the shell helper") }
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
            Badge("ON", Color(0xFF2E9E5B))
        } else {
            TextButton(onClick = onGrant) { Text("Grant") }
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
        title = "Catalog",
        caption = "What the Tweaks tab is allowed to list.",
    ) {
        GroupRow(
            title = "Unlock the experimental category",
            description = "Real commands whose outcome depends on your OriginOS build. They run " +
                "the same probe-then-journal dance as everything else, but they are not " +
                "verified on every build.",
            leading = { RowIcon(Icons.Filled.Tune) },
            trailing = {
                Switch(
                    checked = state.experimentalEnabled,
                    onCheckedChange = { viewModel.setExperimental(it) },
                )
            },
        )
        GroupRow(
            title = "Verified tweaks only",
            description = "Hide community entries that were never confirmed on hardware.",
            leading = { RowIcon(Icons.Filled.Check) },
            trailing = {
                Switch(
                    checked = state.verifiedOnly,
                    onCheckedChange = { viewModel.setVerifiedOnly(it) },
                )
            },
        )
        GroupRowLast(
            title = "Advanced tools",
            description = "Show the command console and the shortcuts to Android's hidden " +
                "screens. Nothing else changes while this is off.",
            leading = { RowIcon(Icons.Filled.Terminal) },
            trailing = {
                Switch(
                    checked = state.advancedMode,
                    onCheckedChange = { viewModel.setAdvancedMode(it) },
                )
            },
        )
    }

    SectionGroup(
        title = "Home-screen components",
        caption = "Two atomic components ship with the app: a 2×2 refresh tile and a 4×2 status " +
            "tile. Add them from your launcher's widget picker — no setting needed here.",
    ) {
        GroupRowLast(
            title = "Refresh rate tile",
            description = "Pin the panel at its maximum, or hand it back to the system, with one " +
                "tap and no Shizuku.",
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
        title = "Console",
        caption = "The same runner the tweaks use, exposed for one-off commands.",
    ) {
        GroupRowLast(
            title = "Open the console",
            description = if (state.shizuku.ready) {
                "Commands run as the shell user. `adb shell` prefixes are accepted."
            } else {
                "Commands run as this app until Shizuku is up."
            },
            leading = { RowIcon(Icons.Filled.Terminal) },
            trailing = { Chevron() },
            onClick = { onNavigate("console") },
        )
    }

    SectionGroup(
        title = "Android screens",
        caption = "The system hides these behind developer options; these rows open them.",
    ) {
        GroupRow(
            title = "Developer options",
            description = "Animation scales, USB debugging, display overrides.",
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
            title = "App info",
            description = "Permissions, storage and the system's own view of this app.",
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

    SectionGroup(title = "Documentation") {
        GroupRowLast(
            title = "The docs folder",
            description = "What every tweak actually writes, and the OriginOS look notes.",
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
) {
    SectionGroup(
        title = stringResource(R.string.journal_title),
        caption = "The exact inverse of every change made from this app, captured before each " +
            "write.",
    ) {
        if (state.journal.isEmpty()) {
            Column(Modifier.padding(16.dp)) {
                EmptyHint(stringResource(R.string.journal_empty))
            }
        } else {
            state.journal.forEachIndexed { index, entry ->
                GroupRow(
                    title = entry.name,
                    description = "${entry.tweakId} · ${entry.appliedAt} · " +
                        "${entry.inverse.size} inverse op(s)",
                    divider = index != state.journal.lastIndex,
                    trailing = {
                        TextButton(onClick = { viewModel.revertTweak(entry.tweakId) }) {
                            Text(stringResource(R.string.action_revert))
                        }
                    },
                )
            }
            Column(Modifier.padding(16.dp)) {
                Button(onClick = onRevertAll) {
                    Text(stringResource(R.string.action_revert_all))
                }
            }
        }
    }

    SectionGroup(
        title = "Last resort",
        caption = "Reachable even when the interface is unusable from a bad density change.",
    ) {
        GroupRowLast(
            title = stringResource(R.string.panic_reset),
            description = stringResource(R.string.panic_reset_summary),
            leading = { RowIcon(Icons.Filled.Restore, tint = MaterialTheme.colorScheme.error) },
            trailing = {
                TextButton(onClick = onPanic) {
                    Text(
                        "Reset",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
        )
    }
}

// ---------------------------------------------------------------------------
// About
// ---------------------------------------------------------------------------

@Composable
private fun AboutPane(onOpenUrl: (String) -> Unit) {
    SectionGroup(title = "This build") {
        Box(Modifier.padding(18.dp)) { BrandLockup() }
    }

    SectionGroup(
        title = "Version",
        caption = "The catalog ships inside the APK, so the app and the CLI can never disagree " +
            "about what a tweak does.",
    ) {
        GroupRow(
            title = "Version",
            trailing = { Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyMedium) },
        )
        GroupRowLast(
            title = "Licence",
            description = "Open source. The tweak catalog is plain JSON.",
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = { Chevron() },
            onClick = {
                onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/blob/main/LICENSE")
            },
        )
    }

    SectionGroup(title = "Links") {
        GroupRow(
            title = "Source code",
            description = "github.com/cameleonnbss/originos-toolkit",
            leading = { RowIcon(Icons.Filled.Description) },
            trailing = { Chevron() },
            onClick = { onOpenUrl("https://github.com/cameleonnbss/originos-toolkit") },
        )
        GroupRowLast(
            title = "Report a bug",
            description = "The issue template asks for the exact command output.",
            leading = { RowIcon(Icons.Filled.Info) },
            trailing = { Chevron() },
            onClick = { onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/issues/new") },
        )
    }
}
