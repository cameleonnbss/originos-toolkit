package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.FrameLock
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup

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
 */
@Composable
fun RefreshScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onRequestUsageAccess: () -> Unit,
) {
    var editing by remember { mutableStateOf<AppEntry?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (state.apps.isEmpty()) viewModel.loadApps()
    }

    val services = listOfNotNull(
        state.currentRefreshRate?.let { "%.0f Hz now".format(it) },
        state.supportedRates.takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { "%.0f".format(it) }
    ).joinToString("  ·  ")

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // The one number worth reading from across the room.
        SectionGroup(
            title = "Panel",
            caption = services.ifBlank { null },
        ) {
            GroupRow(
                title = "Refresh now",
                description = "What the screen is doing at this moment.",
                trailing = {
                    Text(
                        state.currentRefreshRate?.let { "%.0f Hz".format(it) } ?: "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            )
            GroupRow(
                title = "Peak setting",
                description = "The highest rate the system will allow.",
                trailing = {
                    Text(
                        state.snapshot?.peakRefreshRate ?: "system default",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            GroupRowLast(
                title = "Default for other apps",
                description = "Used for any app without its own override below.",
                trailing = {
                    Text(
                        state.defaultRefreshRate.takeIf { it > 0 }?.let { "$it Hz" } ?: "system",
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
                        allLabel = "System default",
                    )
                },
            )
        }

        // A lock is not the same choice as "force maximum": both keys go to the
        // same value, so the panel can neither climb above it nor drop below it.
        // 60 is how a 120 Hz phone is made to behave like a 60 Hz one.
        SectionGroup(
            title = "Frame-rate lock",
            caption = FrameLock.describe(state.frameLockHz.takeIf { it > 0 }),
        ) {
            GroupRowLast(
                title = "Pin the panel",
                description = if (state.frameLockHz > 0) {
                    "Locked at ${state.frameLockHz} Hz on both peak and minimum."
                } else {
                    "Writes peak and minimum together, so the rate cannot move."
                },
                trailing = {
                    if (state.frameLockHz > 0) {
                        Badge(FrameLock.label(state.frameLockHz), MaterialTheme.colorScheme.primary)
                    } else {
                        Text(
                            "unlocked",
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
                    allLabel = "Unlocked",
                )
                if (!state.canWrite) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Needs Shizuku or the \"modify system settings\" grant: the two keys " +
                            "live in the system namespace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        SectionGroup(
            title = "Watcher",
            caption = "Pins the rate of whatever is in front, and gives it back when you leave.",
        ) {
            GroupRowLast(
                title = "Follow the foreground app",
                description = when {
                    state.watcherEnabled -> "Running."
                    !state.canWrite -> "Needs Shizuku or the system-settings grant."
                    else -> "Off. Needs usage access to know which app is in front."
                },
                trailing = {
                    Switch(
                        checked = state.watcherEnabled,
                        onCheckedChange = { if (!viewModel.toggleWatcher()) onRequestUsageAccess() },
                    )
                },
            )
        }

        SectionGroup(
            title = "Per-app overrides",
            caption = "${state.perAppRates.size} app(s) pinned.",
        ) {
            Column(Modifier.padding(16.dp)) {
                SearchField(query, { query = it }, "Search installed apps")
                if (state.perAppRates.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = { viewModel.clearPerAppRates() },
                        modifier = Modifier.padding(start = 0.dp),
                    ) { Text("Clear every override") }
                }
            }
            if (state.apps.isEmpty()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    EmptyHint("No app list yet. Tap refresh to read the launcher apps.")
                    Button(onClick = { viewModel.loadApps() }) { Text("Load apps") }
                }
            } else {
                val filtered = state.apps.filter {
                    query.isBlank() ||
                        it.label.contains(query, ignoreCase = true) ||
                        it.packageName.contains(query, ignoreCase = true)
                }
                // Pinned apps sort to the top: the list is long and the ones you
                // set are the ones you come back to.
                val ordered = filtered.sortedByDescending { state.perAppRates[it.packageName] != null }
                if (ordered.isEmpty()) {
                    Column(Modifier.padding(16.dp)) { EmptyHint("Nothing matches \"$query\".") }
                }
                ordered.take(120).forEachIndexed { index, app ->
                    val rate = state.perAppRates[app.packageName]
                    GroupRow(
                        title = app.displayLabel(),
                        description = app.packageName,
                        divider = index != ordered.take(120).lastIndex,
                        onClick = { editing = app },
                        trailing = {
                            if (rate != null) {
                                Badge("$rate Hz", MaterialTheme.colorScheme.primary)
                            } else {
                                Text(
                                    "default",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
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
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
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
            val options: List<Pair<Int?, String>> =
                listOf(null to "System default") + rates.distinct().sorted().map { it to "$it Hz" }
            Column {
                options.forEach { option ->
                    val selected = option.first == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(option.first) }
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
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}