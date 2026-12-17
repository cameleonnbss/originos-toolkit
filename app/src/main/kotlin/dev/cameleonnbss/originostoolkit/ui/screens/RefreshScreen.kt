package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.AppOrder
import dev.cameleonnbss.originostoolkit.core.FrameLock
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.components.ShowMoreButton

/** Apps added by one tap of "Show more" in the per-app picker. */
private const val APP_PAGE_SIZE = 60

/**
 * The flagship screen: pick a refresh rate per app.
 *
 * OriginOS decides for you which apps are allowed to run above 60/90 Hz. This
 * lets you decide instead, and keeps the battery honest by restoring the
 * original values the moment you leave the app.
 *
 * The page is ordered by what someone actually came here for: what the panel
 * is doing right now, then the one switch that makes the rest work, then the
 * apps. Everything else is a footnote underneath.
 *
 * Every label is read through `stringResource`, so the screen follows the
 * language picked in Settings rather than staying English.
 */
@Composable
fun RefreshScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onRequestUsageAccess: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    // The picker and the clear confirmation are dialogs: recreating the
    // activity must keep them open on the same app instead of dropping the
    // user back on the list mid-action.
    var editingPackage by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = state.apps.firstOrNull { app -> app.packageName == editingPackage }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    // A rotation or a look change recreates the activity: keep the search.
    var query by rememberSaveable { mutableStateOf("") }
    // A new query starts again from the first page of results.
    var visibleCount by rememberSaveable(query) { mutableStateOf(APP_PAGE_SIZE) }

    LaunchedEffect(Unit) {
        if (state.apps.isEmpty()) viewModel.loadApps()
    }

    // Rates are formatted here, where the resource can be read: a `String.format`
    // outside composition would freeze the locale at first draw.
    val services = listOfNotNull(
        state.currentRefreshRate?.let { stringResource(R.string.refresh_hz_now, it) },
        state.supportedRates.takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { "%.0f".format(it) },
    ).joinToString("  ·  ")

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Refresh writes live settings. Without a write route, say so before
        // the read-only values, rather than after three disabled rows. The
        // settings grant alone is enough here, so Shizuku being off is not a
        // blocker when that grant is present.
        if (!state.canWrite) {
            ShizukuEmptyState(
                state = state,
                onRetry = { viewModel.retryShizuku() },
                onOpenHelp = onOpenHelp,
            )
        }

        // The one number worth reading from across the room.
        SectionGroup(
            title = stringResource(R.string.refresh_section_panel),
            caption = services.ifBlank { null },
        ) {
            GroupRow(
                title = stringResource(R.string.refresh_now_title),
                description = stringResource(R.string.refresh_now_desc),
                trailing = {
                    Text(
                        state.currentRefreshRate?.let { stringResource(R.string.refresh_hz, it) } ?: "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            )
            GroupRow(
                title = stringResource(R.string.refresh_peak_title),
                description = stringResource(R.string.refresh_peak_desc),
                trailing = {
                    Text(
                        state.snapshot?.peakRefreshRate
                            ?: stringResource(R.string.refresh_peak_value_system),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            GroupRowLast(
                title = stringResource(R.string.refresh_default_title),
                description = stringResource(R.string.refresh_default_desc),
                trailing = {
                    Text(
                        state.defaultRefreshRate.takeIf { it > 0 }?.let { "$it Hz" }
                            ?: stringResource(R.string.refresh_default_value_system),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                content = {
                    // No "0" entry: the pill row's own "System default" is the
                    // null selection, and listing it twice made the same choice
                    // appear as two different filters.
                    val options = buildList {
                        state.supportedRates.forEach { add(it.toInt().toString() to "${it.toInt()} Hz") }
                        if (state.supportedRates.none { it >= 144f }) add("144" to "144 Hz")
                    }
                    PillRow(
                        options = options,
                        selected = state.defaultRefreshRate.toString(),
                        onSelect = { value ->
                            viewModel.setDefaultRefreshRate(value?.toIntOrNull() ?: 0)
                        },
                        allLabel = stringResource(R.string.refresh_system_default),
                        enabled = state.canWrite,
                    )
                    if (!state.canWrite) {
                        Spacer(Modifier.height(6.dp))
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

        // A lock is not the same choice as "force maximum": both keys go to the
        // same value, so the panel can neither climb above it nor drop below it.
        // 60 is how a 120 Hz phone is made to behave like a 60 Hz one.
        SectionGroup(
            title = stringResource(R.string.refresh_frame_lock_title),
            caption = FrameLock.describe(state.frameLockHz.takeIf { it > 0 }),
        ) {
            GroupRowLast(
                title = stringResource(R.string.refresh_pin_title),
                description = if (state.frameLockHz > 0) {
                    stringResource(R.string.refresh_pin_desc_locked, state.frameLockHz)
                } else {
                    stringResource(R.string.refresh_pin_desc_unlocked)
                },
                trailing = {
                    if (state.frameLockHz > 0) {
                        Badge(FrameLock.label(state.frameLockHz), MaterialTheme.colorScheme.primary)
                    } else {
                        Text(
                            stringResource(R.string.refresh_pin_value_unlocked),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            ) {
                val rates = FrameLock.CHOICES.filter { hz ->
                    state.supportedRates.isEmpty() || state.supportedRates.any { it >= hz - 1f }
                }.ifEmpty { listOf(60) }
                PillRow(
                    options = rates.map { it.toString() to "$it Hz" },
                    selected = state.frameLockHz.takeIf { it > 0 }?.toString(),
                    onSelect = { value ->
                        val hz = value?.toIntOrNull()
                        if (hz != null && hz != state.frameLockHz) viewModel.lockFrameRate(hz)
                    },
                    allLabel = stringResource(R.string.refresh_pin_value_unlocked_caps),
                    enabled = state.canWrite,
                )
                if (!state.canWrite) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.refresh_lock_needs_access),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    InlineLink(
                        text = stringResource(R.string.access_help_settings),
                        onClick = onOpenHelp,
                    )
                }
            }
        }

        SectionGroup(
            title = stringResource(R.string.refresh_watcher_title),
            caption = stringResource(R.string.refresh_watcher_caption),
        ) {
            GroupRowLast(
                title = stringResource(R.string.refresh_watcher_row),
                description = when {
                    // A watcher that cannot write is not doing its job, so the
                    // missing grant is the more useful sentence even when the
                    // switch is on.
                    !state.canWrite -> stringResource(R.string.refresh_watcher_needs_write)
                    state.watcherEnabled -> stringResource(R.string.refresh_watcher_running)
                    else -> stringResource(R.string.refresh_watcher_off)
                },
                trailing = {
                    val watcherLabel = stringResource(R.string.refresh_watcher_row)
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
            )
        }

        SectionGroup(
            title = stringResource(R.string.refresh_per_app_title),
            caption = stringResource(R.string.refresh_per_app_caption, state.perAppRates.size),
        ) {
            Column(Modifier.padding(16.dp)) {
                SearchField(
                    query,
                    { query = it },
                    stringResource(R.string.refresh_search_apps),
                )
                if (!state.canWrite) {
                    Spacer(Modifier.height(6.dp))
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
                if (state.perAppRates.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier
                            .padding(start = 0.dp)
                            .testTag("refresh.clear"),
                        enabled = state.canWrite,
                    ) { Text(stringResource(R.string.refresh_clear_overrides)) }
                }
            }
            if (state.apps.isEmpty()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    EmptyHint(stringResource(R.string.refresh_no_app_list))
                    // The launcher list comes from PackageManager, so it
                    // reads fine without Shizuku. Only the rates need access.
                    Button(onClick = { viewModel.loadApps() }) {
                        Text(stringResource(R.string.refresh_load_apps))
                    }
                }
            } else {
                // Filtered and sorted once per list or query change, not once
                // per row on every recomposition. Pinned apps sort to the top:
                // the list is long and the ones you set are the ones you come
                // back to. It is shown in pages so every app is reachable.
                val allVisible = remember(state.apps, state.perAppRates, query) {
                    AppOrder.refreshApps(state.apps, query, state.perAppRates.keys)
                }
                val visible = allVisible.take(visibleCount)
                val remaining = allVisible.size - visible.size
                if (allVisible.isEmpty()) {
                    Column(Modifier.padding(16.dp)) {
                        EmptyHint(stringResource(R.string.refresh_no_match, query))
                    }
                }
                visible.forEachIndexed { index, app ->
                    val rate = state.perAppRates[app.packageName]
                    GroupRow(
                        title = app.displayLabel(),
                        description = app.packageName,
                        modifier = Modifier.testTag("refresh.app.${app.packageName}"),
                        divider = index != visible.lastIndex || remaining > 0,
                        onClick = if (state.canWrite) {
                            { editingPackage = app.packageName }
                        } else {
                            null
                        },
                        trailing = {
                            if (rate != null) {
                                Badge("$rate Hz", MaterialTheme.colorScheme.primary)
                            } else {
                                Text(
                                    stringResource(R.string.refresh_rate_default),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    )
                }
                if (remaining > 0) {
                    val step = minOf(APP_PAGE_SIZE, remaining)
                    ShowMoreButton(
                        step = step,
                        onClick = { visibleCount += step },
                        modifier = Modifier.testTag("refresh.show_more"),
                    )
                }
            }
        }
    }

    editing?.let { app ->
        RatePickerDialog(
            app = app,
            rates = state.supportedRates.map { it.toInt() }.ifEmpty { listOf(60, 90, 120, 144) },
            current = state.perAppRates[app.packageName],
            onPick = { rate ->
                viewModel.setPerAppRate(app.packageName, rate)
                editingPackage = null
            },
            onDismiss = { editingPackage = null },
        )
    }

    if (confirmClear) {
        ClearOverridesDialog(
            count = state.perAppRates.size,
            onConfirm = {
                confirmClear = false
                viewModel.clearPerAppRates()
            },
            onDismiss = { confirmClear = false },
        )
    }
}

/**
 * Clearing every per-app rate is a one-tap loss of the whole list. The button
 * used to fire directly; a short confirmation keeps an accidental tap from
 * wiping a setup that took several visits to build.
 */
@Composable
internal fun ClearOverridesDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.refresh_clear_confirm_title)) },
        text = {
            Text(pluralStringResource(R.plurals.refresh_clear_confirm_body, count, count))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("refresh.clear.confirm"),
            ) {
                Text(
                    stringResource(R.string.refresh_clear_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("refresh.clear.cancel"),
            ) { Text(stringResource(R.string.refresh_cancel)) }
        },
    )
}

@Composable
private fun RatePickerDialog(
    app: AppEntry,
    rates: List<Int>,
    current: Int?,
    onPick: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.displayLabel()) },
        text = {
            val systemDefault = stringResource(R.string.refresh_system_default)
            val options: List<Pair<Int?, String>> =
                listOf(null to systemDefault) + rates.distinct().sorted().map { it to "$it Hz" }
            // Scrolls inside the dialog. At 2x font the list is taller than the
            // dialog and used to push the cancel button off the bottom.
            Column(
                Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { option ->
                    val selected = option.first == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onPick(option.first) },
                            )
                            .testTag("rate.option.${option.first ?: "system"}")
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            option.second,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.refresh_cancel)) }
        },
    )
}
