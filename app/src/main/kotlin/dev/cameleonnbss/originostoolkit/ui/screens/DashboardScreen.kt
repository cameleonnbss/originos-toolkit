package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.DeviceMetrics
import dev.cameleonnbss.originostoolkit.core.DeviceSnapshot
import dev.cameleonnbss.originostoolkit.core.Suggestion
import dev.cameleonnbss.originostoolkit.core.SuggestionKind
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import dev.cameleonnbss.originostoolkit.ui.components.DangerProfileDialog
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.HeroCard
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.PanelCard
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.components.pressable
import dev.cameleonnbss.originostoolkit.ui.theme.glassPanel
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import dev.cameleonnbss.originostoolkit.ui.theme.stateColor

@Composable
fun DashboardScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onNavigate: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRequestOverlayAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    // Stored by profile id so the warning survives a rotation or a look change.
    var pendingDangerProfileId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val snapshot = state.snapshot

        // The lockup from the icon mock-up, where the words can actually be read:
        // a launcher icon is cropped to its 66dp safe circle and would lose them.
        HeroCard()

        // The live numbers an OriginOS atomic component shows first: charge,
        // storage and RAM. Read with the app's own APIs on every resume.
        snapshot?.let { LiveStatusStrip(it) }

        // One silent check per launch. A newer release gets a small row, not a
        // dialog; an offline phone and a current install see nothing extra.
        LaunchedEffect(Unit) { viewModel.checkForUpdateBanner() }
        state.updateBanner?.let { banner ->
            UpdateBannerRow(
                version = banner.version,
                onOpen = { onOpenUrl(banner.url) },
                onDismiss = { viewModel.dismissUpdateBanner() },
            )
        }

        // The one sentence that explains why half of the catalogue is grey when
        // Shizuku is off, with the button that opens it. It sits above the
        // advice and the device table so it cannot be missed.
        ShizukuEmptyState(
            state = state,
            onRetry = { viewModel.retryShizuku() },
            onOpenHelp = onOpenHelp,
        )

        // OriginOS's home screen is a grid of atomic components, and its quick
        // panel is the row of tiles people reach for. The same four doors sit
        // here in every look: square G2 tiles, tonal pebbles, or glass wafers.
        QuickPanel(onNavigate)

        // What the app read about this phone at launch. Shown above the device
        // table on purpose: an advice card nobody scrolls to is not advice.
        if (state.suggestions.isNotEmpty()) {
            SuggestionsCard(
                suggestions = state.suggestions,
                tweaks = state.catalog.tweaks,
                onPreview = { viewModel.previewTweak(it) },
                onGrantSettings = { viewModel.requestWriteSettings() },
                // requestShizukuPermission() is a no-op when Shizuku's binder is
                // not running. Send that case to the page that explains how to
                // start it, instead of a button that does nothing.
                onGrantShizuku = {
                    if (state.shizuku.binderAlive) {
                        viewModel.requestShizukuPermission()
                    } else {
                        onOpenHelp()
                    }
                },
                onDismiss = { viewModel.dismissSuggestion(it) },
            )
        }

        SectionGroup(title = stringResource(R.string.dash_section_device)) {
            if (snapshot == null) {
                Column(Modifier.padding(16.dp)) { EmptyHint(stringResource(R.string.dash_reading)) }
            } else {
                val rows = snapshotRows(snapshot, state.currentRefreshRate)
                rows.forEachIndexed { index, row ->
                    GroupRow(
                        title = row.first,
                        divider = index != rows.lastIndex,
                        trailing = {
                            Text(
                                row.second,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                            )
                        },
                    )
                }
            }
        }

        // Two separate facts, and they used to be conflated: *which vendor* this
        // is, and whether its version string can be read. A Vivo phone whose
        // build does not publish `ro.vivo.os.version` is still a Vivo phone, and
        // telling its owner otherwise was wrong (issue #13).
        if (snapshot != null && snapshot.isVivo && snapshot.originOsLabel == null) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(
                    R.string.dash_vendor_note,
                    stringResource(
                        if (snapshot.viaShell) {
                            R.string.dash_vendor_note_published
                        } else {
                            R.string.dash_vendor_note_shell
                        },
                    ),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp),
            )
        }

        val shellFree = state.catalog.tweaks.count { Access.runsWithoutShizuku(it) }

        SectionGroup(
            title = stringResource(R.string.dash_section_access),
            caption = stringResource(R.string.dash_access_caption),
        ) {
            GroupRow(
                title = stringResource(R.string.dash_settings_title),
                description = if (state.writeSettingsGranted) {
                    stringResource(
                        R.string.dash_settings_granted,
                        shellFree,
                        state.catalog.tweaks.size,
                    )
                } else {
                    stringResource(
                        R.string.dash_settings_not_granted,
                        shellFree,
                        state.catalog.tweaks.size,
                    )
                },
                leading = { RowIcon(Icons.Filled.Tune) },
                trailing = {
                    if (state.writeSettingsGranted) {
                        Badge(stringResource(R.string.dash_badge_on), stateColor(true))
                    } else {
                        TextButton(onClick = { viewModel.requestWriteSettings() }) {
                            Text(stringResource(R.string.dash_grant))
                        }
                    }
                },
            )
            GroupRowLast(
                title = stringResource(R.string.dash_shizuku_title),
                description = when {
                    !state.shizuku.binderAlive ->
                        stringResource(
                            R.string.dash_shizuku_not_running,
                            state.catalog.tweaks.size - shellFree,
                        )
                    !state.shizuku.permissionGranted ->
                        stringResource(R.string.dash_shizuku_not_authorised)
                    else -> stringResource(R.string.dash_shizuku_ready)
                },
                leading = { RowIcon(Icons.Filled.Build) },
                trailing = {
                    when {
                        !state.shizuku.binderAlive ->
                            TextButton(
                                onClick = { onOpenUrl("https://shizuku.rikka.app/guide/setup/") },
                            ) { Text(stringResource(R.string.dash_set_up)) }
                        !state.shizuku.permissionGranted ->
                            TextButton(onClick = { viewModel.requestShizukuPermission() }) {
                                Text(stringResource(R.string.dash_grant))
                            }
                        else -> Badge(stringResource(R.string.dash_badge_ready), stateColor(true))
                    }
                },
            )
            // The helper is a second process Shizuku starts for us, and it can
            // die (or never call back) independently of Shizuku itself. Rather
            // than send the user to restart Shizuku, offer to rebuild it here.
            state.helperError?.let { reason ->
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    InlineLink(
                        text = stringResource(R.string.dash_restart_helper),
                        onClick = { viewModel.retryHelper() },
                    )
                }
            }
        }

        SectionGroup(title = stringResource(R.string.dash_section_live)) {
            GroupRow(
                title = stringResource(R.string.dash_overlay_title),
                description = stringResource(R.string.dash_overlay_desc),
                leading = { RowIcon(Icons.Filled.Speed) },
                trailing = {
                    val overlayLabel = stringResource(R.string.dash_overlay_title)
                    Switch(
                        checked = state.overlayEnabled,
                        onCheckedChange = { if (!viewModel.toggleOverlay()) onRequestOverlayAccess() },
                        modifier = Modifier.semantics { contentDescription = overlayLabel },
                    )
                },
            )
            GroupRow(
                title = stringResource(R.string.dash_watcher_title),
                description = if (state.canWrite) {
                    stringResource(R.string.dash_watcher_desc)
                } else {
                    stringResource(R.string.tweaks_hint_settings)
                },
                leading = { RowIcon(Icons.Filled.Settings) },
                trailing = {
                    val watcherLabel = stringResource(R.string.dash_watcher_title)
                    Switch(
                        checked = state.watcherEnabled,
                        enabled = state.canWrite,
                        onCheckedChange = if (state.canWrite) {
                            { if (!viewModel.toggleWatcher()) onRequestUsageAccess() }
                        } else {
                            null
                        },
                        modifier = Modifier.semantics { contentDescription = watcherLabel },
                    )
                },
                content = if (state.canWrite) {
                    null
                } else {
                    {
                        InlineLink(
                            text = stringResource(R.string.access_help_settings),
                            onClick = onOpenHelp,
                        )
                    }
                },
            )
            GroupRowLast(
                title = stringResource(R.string.dash_timings_title),
                description = stringResource(R.string.dash_timings_desc),
                leading = { RowIcon(Icons.Filled.Memory) },
                trailing = {
                    TextButton(
                        onClick = { viewModel.sampleSurfaceFlinger() },
                        enabled = state.shizuku.ready,
                    ) {
                        Text(stringResource(R.string.dash_sample))
                    }
                },
                content = if (state.shizuku.ready) {
                    null
                } else {
                    {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge(
                                stringResource(R.string.comp_badge_needs_shizuku),
                                MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(2.dp))
                            InlineLink(
                                text = stringResource(R.string.access_help_shizuku),
                                onClick = onOpenHelp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                },
            )
        }

        // One tap for the daily question "put back what I just changed". The
        // journal already lists every entry, but the last one should not need a
        // scroll to the bottom of the page.
        val lastEntry = state.journal.lastOrNull()
        if (lastEntry != null) {
            val lastTweak = state.catalog.tweak(lastEntry.tweakId)
            val undoReady = lastTweak?.let { state.canRun(it) } ?: state.canWrite
            SectionGroup(title = stringResource(R.string.dash_last_change_title)) {
                GroupRowLast(
                    title = lastEntry.name,
                    description = stringResource(R.string.dash_last_change_desc),
                    leading = { RowIcon(Icons.Filled.History) },
                    trailing = {
                        FilledTonalButton(
                            onClick = { viewModel.revertTweak(lastEntry.tweakId) },
                            enabled = undoReady,
                        ) { Text(stringResource(R.string.dash_undo)) }
                    },
                    content = if (undoReady) {
                        null
                    } else {
                        {
                            Text(
                                stringResource(R.string.dash_last_change_unavailable),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                )
            }
        }

        SectionGroup(
            title = stringResource(R.string.dash_section_profiles),
            caption = stringResource(R.string.dash_profiles_caption),
        ) {
            RowDividerList(
                items = state.catalog.profiles,
                empty = {
                    Column(Modifier.padding(16.dp)) {
                        EmptyHint(stringResource(R.string.dash_no_profiles))
                    }
                },
            ) { profile, isLast ->
                val resolved = state.catalog.resolve(listOf(profile.id))
                val runnable = resolved.isNotEmpty() && resolved.all { state.canRun(it) }
                val needsShell = resolved.any { !Access.runsWithoutShizuku(it) }
                GroupRow(
                    title = profile.name,
                    description = stringResource(
                        R.string.dash_profile_meta,
                        profile.blurb,
                        resolved.size,
                    ),
                    divider = !isLast,
                    onClick = { viewModel.previewIds(listOf(profile.id)) },
                    trailing = {
                        FilledTonalButton(
                            onClick = {
                                val unsafe = resolved.filter(DangerCopy::requiresConfirmation)
                                if (unsafe.isEmpty()) {
                                    viewModel.applyIds(listOf(profile.id))
                                } else {
                                    pendingDangerProfileId = profile.id
                                }
                            },
                            enabled = runnable,
                        ) {
                            Text(stringResource(R.string.dash_apply))
                        }
                    },
                    content = if (!needsShell) {
                        null
                    } else {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Badge(
                                    stringResource(R.string.comp_badge_needs_shizuku),
                                    MaterialTheme.colorScheme.primary,
                                )
                                if (!runnable) {
                                    Spacer(Modifier.width(2.dp))
                                    InlineLink(
                                        text = stringResource(R.string.access_help_shizuku),
                                        onClick = onOpenHelp,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    },
                )
            }
            GroupRowLast(
                title = stringResource(R.string.profiles_entry_title),
                description = stringResource(R.string.profiles_entry_desc),
                leading = { RowIcon(Icons.Filled.FileUpload) },
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = { onNavigate("profiles") },
            )
        }

        SectionGroup(title = stringResource(R.string.dash_section_discover)) {
            GroupRowLast(
                title = stringResource(R.string.dash_discover_title),
                description = stringResource(
                    R.string.dash_discover_meta,
                    state.catalog.awesome.sumOf { it.entries.size },
                ),
                leading = { RowIcon(Icons.Filled.Explore) },
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = { onNavigate("awesome") },
            )
        }

        SectionGroup(
            title = stringResource(R.string.dash_section_journal),
            caption = stringResource(R.string.dash_journal_caption),
        ) {
            if (state.journal.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(stringResource(R.string.dash_journal_empty))
                }
            } else {
                state.journal.takeLast(5).reversed().forEachIndexed { index, entry ->
                    val last = index == state.journal.takeLast(5).lastIndex
                    GroupRow(
                        title = entry.name,
                        description = stringResource(
                            R.string.dash_journal_entry,
                            entry.tweakId,
                            entry.inverse.size,
                        ),
                        divider = !last,
                        trailing = {
                            val entryRunnable = state.catalog.tweaks
                                .firstOrNull { it.id == entry.tweakId }
                                ?.let { state.canRun(it) }
                                ?: false
                            TextButton(
                                onClick = { viewModel.revertTweak(entry.tweakId) },
                                enabled = entryRunnable,
                            ) {
                                Text(stringResource(R.string.dash_undo))
                            }
                        },
                    )
                }
                GroupRowLast(
                    title = stringResource(R.string.dash_revert_all),
                    description = stringResource(R.string.dash_revert_all_desc, state.journal.size),
                    trailing = {
                        TextButton(
                            onClick = { onNavigate("emergency") },
                            enabled = state.canWrite,
                        ) {
                            Text(stringResource(R.string.dash_revert))
                        }
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    pendingDangerProfileId?.let { profileId ->
        val profile = state.catalog.profile(profileId)
        val unsafe = profile?.let { resolved ->
            state.catalog.resolve(listOf(resolved.id)).filter(DangerCopy::requiresConfirmation)
        }.orEmpty()
        if (profile != null && unsafe.isNotEmpty()) {
            DangerProfileDialog(
                profileName = profile.name,
                tweaks = unsafe,
                onConfirm = {
                    pendingDangerProfileId = null
                    viewModel.applyIds(listOf(profile.id))
                },
                onDismiss = { pendingDangerProfileId = null },
            )
        }
    }
}

@Composable
private fun UpdateBannerRow(version: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    PanelCard(Modifier.testTag("dashboard.update.banner")) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RowIcon(Icons.Filled.Info, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.update_banner_title, version),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(R.string.update_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onOpen) {
                Text(stringResource(R.string.update_banner_open))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.update_banner_dismiss),
                )
            }
        }
    }
}

/**
 * Live device numbers under the hero: battery, free storage and free RAM.
 *
 * They are read with unprivileged APIs, so they work with or without Shizuku.
 * A narrow phone or a large font stacks the three tiles so labels and captions
 * keep their full width.
 */
@Composable
internal fun LiveStatusStrip(snapshot: DeviceSnapshot) {
    if (
        snapshot.batteryPercent == null &&
        snapshot.storageFreeBytes == null &&
        snapshot.ramFreeBytes == null
    ) {
        return
    }
    val metrics = buildList {
        snapshot.batteryPercent?.let { percent ->
            add(
                LiveMetric(
                    tag = "dash.status.battery",
                    icon = if (snapshot.charging) {
                        Icons.Filled.BatteryChargingFull
                    } else {
                        Icons.Filled.BatteryFull
                    },
                    label = stringResource(R.string.dash_live_battery),
                    value = stringResource(R.string.dash_live_percent, percent),
                    caption = stringResource(
                        if (snapshot.charging) {
                            R.string.dash_live_charging
                        } else {
                            R.string.dash_live_on_battery
                        },
                    ),
                ),
            )
        }
        val storageFree = snapshot.storageFreeBytes
        val storageTotal = snapshot.storageTotalBytes
        if (storageFree != null && storageTotal != null) {
            add(
                LiveMetric(
                    tag = "dash.status.storage",
                    icon = Icons.Filled.Storage,
                    label = stringResource(R.string.dash_live_storage),
                    value = stringResource(R.string.dash_live_gb, DeviceMetrics.gigabytes(storageFree)),
                    caption = stringResource(
                        R.string.dash_live_total,
                        stringResource(R.string.dash_live_gb, DeviceMetrics.gigabytes(storageTotal)),
                    ),
                ),
            )
        }
        val ramFree = snapshot.ramFreeBytes
        val ramTotal = snapshot.ramTotalBytes
        if (ramFree != null && ramTotal != null) {
            add(
                LiveMetric(
                    tag = "dash.status.ram",
                    icon = Icons.Filled.Memory,
                    label = stringResource(R.string.dash_live_ram),
                    value = stringResource(R.string.dash_live_gb, DeviceMetrics.gigabytes(ramFree)),
                    caption = stringResource(
                        R.string.dash_live_total,
                        stringResource(R.string.dash_live_gb, DeviceMetrics.gigabytes(ramTotal)),
                    ),
                ),
            )
        }
    }
    val compact = LocalDensity.current.fontScale >= 1.25f ||
        LocalConfiguration.current.screenWidthDp < 360
    if (compact) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            metrics.forEach { LiveStatusTile(it, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            metrics.forEach { LiveStatusTile(it, Modifier.weight(1f)) }
        }
    }
}

private data class LiveMetric(
    val tag: String,
    val icon: ImageVector,
    val label: String,
    val value: String,
    val caption: String,
)

@Composable
private fun LiveStatusTile(metric: LiveMetric, modifier: Modifier = Modifier) {
    PanelCard(modifier = modifier.testTag(metric.tag)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    metric.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    metric.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                metric.value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                metric.caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The OriginOS quick panel, on the home page.
 *
 * Four atomic tiles, one per daily tab. The shape, fill and edge come from the
 * active look, so the same four doors read as G2 squares in OriginOS, tonal
 * pebbles in Expressive and glass wafers in Liquid Glass. A tile label is two
 * lines at most: at 320dp the four columns are narrow, and the short labels in
 * `strings_dashboard.xml` are written for that width.
 */
@Composable
internal fun QuickPanel(onNavigate: (String) -> Unit) {
    val tiles = listOf(
        Triple(R.string.dash_tile_tweaks, Icons.Filled.Tune, "tweaks"),
        Triple(R.string.dash_tile_refresh, Icons.Filled.Speed, "refresh"),
        Triple(R.string.dash_tile_debloat, Icons.Filled.DeleteSweep, "debloat"),
        Triple(R.string.dash_tile_island, Icons.Filled.NotificationImportant, "originisland"),
    )
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.dash_quick_title).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Four 58dp columns cannot hold "Fréquence" at a large font. On a
            // narrow screen, or as soon as the font grows, the quick panel
            // becomes a 2×2 OriginOS grid instead of ellipsising every label.
            val compact = maxWidth < 340.dp || LocalDensity.current.fontScale >= 1.15f
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tiles.chunked(2).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { (label, icon, route) ->
                                QuickTile(label, icon, route, onNavigate)
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tiles.forEach { (label, icon, route) ->
                        QuickTile(label, icon, route, onNavigate)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.QuickTile(
    @StringRes labelRes: Int,
    icon: ImageVector,
    route: String,
    onNavigate: (String) -> Unit,
) {
    val look = panelLook(elevated = true)
    val shape = MaterialTheme.shapes.medium
    val fill = if (look.sheen) look.fill else look.elevatedFill
    val edge = when {
        look.sheen -> Color.White.copy(alpha = 0.55f)
        look.borderWidth > 0.dp -> look.border
        else -> Color.Transparent
    }
    val accent = MaterialTheme.colorScheme.primary
    // Liquid Glass used to stop at the large panels: these four tiles were flat
    // white wafers with a plain border. They now use the same drawn pane as a
    // card — refracted aura, prismatic rim, drifting specular — so the first
    // screen reads as one material. The other two looks keep their own tile.
    val tileBorder = if (look.borderWidth > 0.dp) look.borderWidth else 1.dp
    val tileSurface = if (look.sheen) {
        Modifier.glassPanel(look.copy(shape = shape))
    } else {
        Modifier.background(fill, shape).border(tileBorder, edge, shape)
    }
    Column(
        Modifier
            .weight(1f)
            .then(tileSurface)
            // After the surface, so the press ripple is not painted underneath
            // the tile it belongs to.
            .testTag("quick.$route")
            .pressable(onClick = { onNavigate(route) })
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .background(accent.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The advice card.
 *
 * One row per suggestion, each dismissible on its own, and nothing is applied
 * from here: a recommendation opens the usual command preview instead. That is
 * the same rule the rest of the app follows — the app never writes anything the
 * user has not seen first.
 */
@Composable
internal fun SuggestionsCard(
    suggestions: List<Suggestion>,
    tweaks: List<Tweak>,
    onPreview: (Tweak) -> Unit,
    onGrantSettings: () -> Unit,
    onGrantShizuku: () -> Unit,
    onDismiss: (String) -> Unit,
) {
    val byId = tweaks.associateBy { it.id }
    SectionGroup(
        title = stringResource(R.string.dash_suggest_title),
        caption = stringResource(R.string.dash_suggest_caption),
    ) {
        suggestions.forEachIndexed { index, suggestion ->
            val tweak = suggestion.tweakId?.let(byId::get)
            val title = when (suggestion.kind) {
                SuggestionKind.NO_ACCESS -> stringResource(R.string.dash_suggest_no_access_title)
                SuggestionKind.ORIGINOS_UNREADABLE ->
                    stringResource(R.string.dash_suggest_originos_title)
                SuggestionKind.REFRESH_HEADROOM ->
                    stringResource(R.string.dash_suggest_refresh_title)
                SuggestionKind.OTHER_VENDOR -> stringResource(R.string.dash_suggest_vendor_title)
                SuggestionKind.TWEAK -> tweak?.name.orEmpty()
            }
            val description = when (suggestion.kind) {
                SuggestionKind.NO_ACCESS -> stringResource(R.string.dash_suggest_no_access_desc)
                SuggestionKind.ORIGINOS_UNREADABLE ->
                    stringResource(R.string.dash_suggest_originos_desc)
                SuggestionKind.REFRESH_HEADROOM -> stringResource(R.string.dash_suggest_refresh_desc)
                SuggestionKind.OTHER_VENDOR -> stringResource(R.string.dash_suggest_vendor_desc)
                SuggestionKind.TWEAK -> stringResource(R.string.dash_suggest_tweak_desc)
            }
            // The action sits under the description and the close button owns
            // the trailing slot. They used to share the top-right corner — the
            // close button was drawn on top of the action — which put two
            // controls at the same coordinates on a narrow phone.
            val action: (@Composable () -> Unit)? = when {
                tweak != null -> {
                    { TextButton(onClick = { onPreview(tweak) }) { Text(stringResource(R.string.dash_suggest_review)) } }
                }
                suggestion.kind == SuggestionKind.NO_ACCESS ||
                    suggestion.kind == SuggestionKind.ORIGINOS_UNREADABLE -> {
                    {
                        TextButton(
                            onClick = if (suggestion.kind == SuggestionKind.NO_ACCESS) {
                                onGrantSettings
                            } else {
                                onGrantShizuku
                            },
                        ) { Text(stringResource(R.string.dash_grant)) }
                    }
                }
                else -> null
            }
            GroupRow(
                title = title,
                description = description,
                divider = index != suggestions.lastIndex,
                leading = {
                    RowIcon(
                        when (suggestion.kind) {
                            SuggestionKind.NO_ACCESS -> Icons.Filled.Build
                            SuggestionKind.REFRESH_HEADROOM -> Icons.Filled.Speed
                            SuggestionKind.ORIGINOS_UNREADABLE -> Icons.Filled.Memory
                            SuggestionKind.OTHER_VENDOR -> Icons.Filled.Explore
                            SuggestionKind.TWEAK -> Icons.Filled.Tune
                        },
                    )
                },
                trailing = {
                    IconButton(onClick = { onDismiss(suggestion.id) }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.dash_suggest_dismiss),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                content = action,
            )
        }
    }
}

/** The device table, in the order a person reads it. */
@Composable
private fun snapshotRows(snapshot: DeviceSnapshot, currentHz: Float?): List<Pair<String, String>> =
    buildList {
        add(stringResource(R.string.dash_label_model) to snapshot.model)
        add(stringResource(R.string.dash_label_brand) to snapshot.brand)
        add(
            stringResource(R.string.dash_label_android) to
                stringResource(R.string.dash_android_value, snapshot.androidRelease, snapshot.sdk),
        )
        add(
            stringResource(R.string.dash_label_originos) to (
                snapshot.originOsLabel ?: stringResource(
                    if (snapshot.isVivo) {
                        R.string.dash_not_published
                    } else {
                        R.string.dash_not_vivo
                    },
                )
                ),
        )
        snapshot.originOsBuild?.let {
            add(stringResource(R.string.dash_label_build) to it)
        }
        snapshot.funTouchVersion?.let {
            add(stringResource(R.string.dash_label_funtouch) to it)
        }
        add(
            stringResource(R.string.dash_label_density) to (
                snapshot.density?.let { d ->
                    if (snapshot.viaShell) {
                        d.toString()
                    } else {
                        stringResource(R.string.dash_density_effective, d)
                    }
                } ?: "—"
                ),
        )
        add(stringResource(R.string.dash_label_resolution) to (snapshot.resolution ?: "—"))
        add(
            stringResource(R.string.dash_label_peak) to
                (snapshot.peakRefreshRate ?: stringResource(R.string.dash_system_default)),
        )
        currentHz?.let {
            add(stringResource(R.string.dash_label_now) to stringResource(R.string.dash_hz, it))
        }
    }

/**
 * Iterates a list into full-width rows, telling the caller which one is last so
 * it can drop its divider. Written as a plain loop rather than a `LazyColumn`
 * because these lists are short and live inside a scrolling page.
 */
@Composable
private fun <T> RowDividerList(
    items: List<T>,
    empty: @Composable () -> Unit,
    row: @Composable (T, Boolean) -> Unit,
) {
    if (items.isEmpty()) {
        empty()
    } else {
        items.forEachIndexed { index, item -> row(item, index == items.lastIndex) }
    }
}

/** Kept here so the debloat screen and the refresh picker label apps the same way. */
fun AppEntry.displayLabel(): String = if (label.isBlank()) packageName else label
