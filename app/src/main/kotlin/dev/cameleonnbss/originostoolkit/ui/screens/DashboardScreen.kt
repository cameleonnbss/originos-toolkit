package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.core.AppEntry
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.HeroCard
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup

@Composable
fun DashboardScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onNavigate: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRequestOverlayAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
) {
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

        SectionGroup(title = "Device") {
            if (snapshot == null) {
                Column(Modifier.padding(16.dp)) { EmptyHint("Reading device properties…") }
            } else {
                val rows = buildList {
                    add("Model" to snapshot.model)
                    add("Brand" to snapshot.brand)
                    add("Android" to "${snapshot.androidRelease} (API ${snapshot.sdk})")
                    add(
                        "OriginOS" to (
                            snapshot.originOsLabel
                                ?: if (snapshot.isVivo) "not published" else "not a Vivo build"
                            ),
                    )
                    snapshot.originOsBuild?.let { add("Build" to it) }
                    snapshot.funTouchVersion?.let { add("FuntouchOS" to it) }
                    add(
                        "Density" to (
                            snapshot.density?.let { d ->
                                "$d${if (snapshot.viaShell) "" else " (effective)"}"
                            } ?: "—"
                            ),
                    )
                    add("Resolution" to (snapshot.resolution ?: "—"))
                    add("Peak refresh" to (snapshot.peakRefreshRate ?: "system default"))
                    state.currentRefreshRate?.let { add("Refresh now" to "%.0f Hz".format(it)) }
                }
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
                "This is a Vivo/iQOO build, but `ro.vivo.os.version` is " +
                    (if (snapshot.viaShell) {
                        "not published by this firmware"
                    } else {
                        "not readable without the shell user"
                    }) + ", so the version stays blank rather than guessed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp),
            )
        }

        val shellFree = state.catalog.tweaks.count { Access.runsWithoutShizuku(it) }

        SectionGroup(
            title = "Access",
            caption = "Two independent routes to the same commands. Either one is enough, and " +
                "neither needs root.",
        ) {
            GroupRow(
                title = "Modify system settings",
                description = if (state.writeSettingsGranted) {
                    "Granted. $shellFree of ${state.catalog.tweaks.size} tweaks apply directly."
                } else {
                    "No extra app, no computer. $shellFree of ${state.catalog.tweaks.size} " +
                        "tweaks only touch the system namespace."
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
                        "Not running. The only route to the shell user with no computer, " +
                            "needed by the other ${state.catalog.tweaks.size - shellFree} tweaks."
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
                    TextButton(
                        onClick = { viewModel.retryHelper() },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text("Restart the shell helper") }
                }
            }
        }

        SectionGroup(title = "Live tools") {
            GroupRow(
                title = "Frame-rate overlay",
                description = "The panel rate, and the real frame rate of the app in front " +
                    "where the device allows it.",
                leading = { RowIcon(Icons.Filled.Speed) },
                trailing = {
                    Switch(
                        checked = state.overlayEnabled,
                        onCheckedChange = { if (!viewModel.toggleOverlay()) onRequestOverlayAccess() },
                    )
                },
            )
            GroupRow(
                title = "Per-app refresh rate",
                description = "Watches the foreground app and pins its rate. Needs usage access.",
                leading = { RowIcon(Icons.Filled.Settings) },
                trailing = {
                    Switch(
                        checked = state.watcherEnabled,
                        onCheckedChange = { if (!viewModel.toggleWatcher()) onRequestUsageAccess() },
                    )
                },
            )
            GroupRowLast(
                title = "Frame timings",
                description = "Samples the last surface latencies, for checking a rate by hand.",
                leading = { RowIcon(Icons.Filled.Memory) },
                trailing = {
                    TextButton(onClick = { viewModel.sampleSurfaceFlinger() }) { Text("Sample") }
                },
            )
        }

        SectionGroup(
            title = "Profiles",
            caption = "Curated bundles. Tapping one previews every command before anything runs.",
        ) {
            RowDividerList(
                items = state.catalog.profiles,
                empty = {
                    Column(Modifier.padding(16.dp)) { EmptyHint("No profiles in the catalog.") }
                },
            ) { profile, isLast ->
                val resolved = state.catalog.resolve(listOf(profile.id))
                GroupRow(
                    title = profile.name,
                    description = "${profile.blurb} · ${resolved.size} tweak(s)",
                    divider = !isLast,
                    onClick = { viewModel.previewIds(listOf(profile.id)) },
                    trailing = {
                        FilledTonalButton(onClick = { viewModel.applyIds(listOf(profile.id)) }) {
                            Text("Apply")
                        }
                    },
                )
            }
        }

        SectionGroup(title = "Discover") {
            GroupRowLast(
                title = "The no-root index",
                description = "${state.catalog.awesome.sumOf { it.entries.size }} tools · " +
                    "debloaters, audio, firewalls, the Shizuku ecosystem",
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
            title = "Revert journal",
            caption = "Every change applied from this app, with the exact inverse captured " +
                "before it was written.",
        ) {
            if (state.journal.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(
                        "Nothing applied yet. Anything you apply is recorded here first, " +
                            "including settings that did not exist before.",
                    )
                }
            } else {
                state.journal.takeLast(5).reversed().forEachIndexed { index, entry ->
                    val last = index == state.journal.takeLast(5).lastIndex
                    GroupRow(
                        title = entry.name,
                        description = "${entry.tweakId} · ${entry.inverse.size} inverse op(s)",
                        divider = !last,
                        trailing = {
                            TextButton(onClick = { viewModel.revertTweak(entry.tweakId) }) {
                                Text("Undo")
                            }
                        },
                    )
                }
                GroupRowLast(
                    title = "Revert everything",
                    description = "${state.journal.size} recorded change(s), undone in reverse " +
                        "order.",
                    trailing = {
                        TextButton(onClick = { viewModel.revertAll() }) { Text("Revert") }
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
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