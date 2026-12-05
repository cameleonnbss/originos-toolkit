package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.BuildConfig
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppLanguage
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup

@Composable
fun SettingsScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    prefs: Prefs,
    onOpenUrl: (String) -> Unit,
    onRequestOverlayAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    permissions: PermissionsState,
) {
    var confirmPanic by remember { mutableStateOf(false) }
    var confirmRevertAll by remember { mutableStateOf(false) }

    // The chosen language is not part of the UI state, because a change restarts
    // the activity: holding it in the view model would only ever be read once.
    val context = LocalContext.current
    var language by remember { mutableStateOf(prefs.languageTag) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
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

        SectionGroup(
            title = "Experimental tweaks",
            caption = "Real commands whose outcome depends on your OriginOS build.",
        ) {
            GroupRowLast(
                title = "Unlock the experimental category",
                description = "They run the same probe-then-journal dance as everything else, " +
                    "but they are not verified on every build.",
                trailing = {
                    Switch(
                        checked = state.experimentalEnabled,
                        onCheckedChange = { viewModel.setExperimental(it) },
                    )
                },
            )
        }

        SectionGroup(
            title = "Revert journal",
            caption = "The exact inverse of every change made from this app, captured before " +
                "each write.",
        ) {
            if (state.journal.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint("Empty. Anything you apply is recorded here first.")
                }
            } else {
                state.journal.forEachIndexed { index, entry ->
                    GroupRow(
                        title = entry.name,
                        description = "${entry.tweakId} · ${entry.appliedAt} · " +
                            "${entry.inverse.size} inverse op(s)",
                        divider = true,
                        trailing = {
                            TextButton(onClick = { viewModel.revertTweak(entry.tweakId) }) {
                                Text("Undo")
                            }
                        },
                    )
                }
                GroupRowLast(
                    title = "Revert everything",
                    description = "All ${state.journal.size} entry(ies), in reverse order.",
                    trailing = {
                        TextButton(onClick = { confirmRevertAll = true }) { Text("Revert") }
                    },
                )
            }
        }

        // The one destructive action in the app, so it gets its own plate and a
        // sentence rather than a button sitting next to "Revert everything".
        SectionGroup(
            title = "Panic reset",
            caption = "Restores factory display density and window size, then replays the " +
                "whole journal in reverse. Safe to run twice.",
        ) {
            GroupRowLast(
                title = "Put the display back",
                description = "For the one bad case: a density that makes the UI hard to read.",
                leading = { RowIcon(Icons.Filled.Block) },
                trailing = {
                    OutlinedButton(onClick = { confirmPanic = true }) { Text("Reset") }
                },
            )
        }

        SectionGroup(
            title = "How the no-root part works",
            caption = "This app never requests root. Every privileged action is a command sent " +
                "through Shizuku, which runs it as the shell user, the same identity as adb " +
                "shell. Anything applied can be undone, and uninstalling the app leaves the " +
                "system exactly as it found it.",
        ) {
            GroupRow(
                title = "Setup guide",
                description = "How to start Shizuku with wireless debugging.",
                leading = { RowIcon(Icons.Filled.Terminal) },
                onClick = { onOpenUrl("https://shizuku.rikka.app/guide/setup/") },
            )
            GroupRowLast(
                title = "Run a diagnostic",
                description = "Samples surface latencies and shows the raw output.",
                leading = { RowIcon(Icons.Filled.Description) },
                onClick = { viewModel.sampleSurfaceFlinger() },
            )
        }

        SectionGroup(
            title = "Catalog",
            caption = "Read from the copy bundled in the APK; nothing is downloaded.",
        ) {
            val rows = listOf(
                "Tweaks" to state.catalog.tweaks.size.toString(),
                "Profiles" to state.catalog.profiles.size.toString(),
                "Curated entries" to state.catalog.awesome.sumOf { it.entries.size }.toString(),
                "Catalog version" to state.catalog.version.toString(),
                "Updated" to state.catalog.updatedAt.ifBlank { "—" },
            )
            rows.forEachIndexed { index, row ->
                GroupRow(
                    title = row.first,
                    divider = index != rows.lastIndex,
                    trailing = {
                        Text(
                            row.second,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
            state.catalogError?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        SectionGroup(title = "About") {
            GroupRow(
                title = "Source code",
                description = "github.com/cameleonnbss/originos-toolkit",
                leading = { RowIcon(Icons.Filled.Description) },
                onClick = { onOpenUrl("https://github.com/cameleonnbss/originos-toolkit") },
            )
            GroupRow(
                title = "MIT licence",
                leading = { RowIcon(Icons.Filled.Lock) },
                onClick = {
                    onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/blob/main/LICENSE")
                },
            )
            GroupRow(
                title = "Version",
                divider = true,
                trailing = {
                    Text(
                        "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            GroupRowLast(
                title = "Network and telemetry",
                trailing = { Badge("NONE", MaterialTheme.colorScheme.onSurfaceVariant) },
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    if (confirmPanic) {
        ConfirmDialog(
            title = "Panic reset?",
            body = "Display metrics go back to factory values and every journaled tweak is " +
                "reverted. Nothing else on the device is touched.",
            confirmLabel = "Reset",
            onConfirm = {
                viewModel.panicReset()
                confirmPanic = false
            },
            onDismiss = { confirmPanic = false },
        )
    }

    if (confirmRevertAll) {
        ConfirmDialog(
            title = "Revert everything?",
            body = "Each recorded tweak is undone with the exact values captured before it was " +
                "applied.",
            confirmLabel = "Revert all",
            onConfirm = {
                viewModel.revertAll()
                confirmRevertAll = false
            },
            onDismiss = { confirmRevertAll = false },
        )
    }
}

/** Whether the two special permissions are currently granted. */
data class PermissionsState(val overlay: Boolean, val usage: Boolean)

@Composable
private fun PermissionRow(
    label: String,
    description: String,
    granted: Boolean,
    onGrant: () -> Unit,
    last: Boolean = false,
) {
    val action: @Composable () -> Unit = {
        if (granted) {
            Badge("GRANTED", MaterialTheme.colorScheme.primary)
        } else {
            OutlinedButton(onClick = onGrant) { Text("Grant") }
        }
    }
    if (last) {
        GroupRowLast(
            title = label,
            description = description,
            leading = { RowIcon(Icons.Filled.Lock) },
            trailing = action,
        )
    } else {
        GroupRow(
            title = label,
            description = description,
            leading = { RowIcon(Icons.Filled.Lock) },
            trailing = action,
        )
    }
}
