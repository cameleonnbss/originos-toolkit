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
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.JournalEntry
import dev.cameleonnbss.originostoolkit.core.ops.Ops
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState

/**
 * Emergency rollback: the list comes before the button.
 *
 * `panicReset` is deliberately blunt: `wm density reset`, `wm size reset`, then
 * every journal entry newest first. That is the right action for a screen that
 * is hard to use, but it is not a button anyone should press blind. This page
 * shows both parts — the fixed display reset and each recorded inverse — before
 * it runs.
 */
@Composable
fun EmergencyRollbackScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val entries = state.journal.asReversed()

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.emergency_back)) }

        Text(
            stringResource(R.string.emergency_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!state.canWrite) {
            ShizukuEmptyState(
                state = state,
                onRetry = { viewModel.retryShizuku() },
                onOpenHelp = onOpenHelp,
            )
        }

        SectionGroup(title = stringResource(R.string.emergency_display_title)) {
            GroupRowLast(
                title = stringResource(R.string.emergency_display_title),
                description = stringResource(R.string.emergency_display_desc),
                leading = { RowIcon(Icons.Filled.Restore) },
            )
        }

        SectionGroup(
            title = stringResource(R.string.emergency_list_title, entries.size),
        ) {
            if (entries.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(stringResource(R.string.emergency_empty))
                }
            } else {
                entries.forEachIndexed { index, entry ->
                    EmergencyEntryRow(entry, last = index == entries.lastIndex)
                }
            }
        }

        if (!state.canWrite) {
            Text(
                stringResource(R.string.emergency_no_access),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            InlineLink(
                text = stringResource(R.string.emergency_help),
                onClick = onOpenHelp,
            )
        }

        Button(
            onClick = { confirm = true },
            enabled = state.canWrite && entries.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.emergency_action))
        }
        Text(
            stringResource(R.string.emergency_action_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (confirm) {
        ConfirmDialog(
            title = stringResource(R.string.emergency_confirm_title),
            body = stringResource(R.string.emergency_confirm_body, entries.size),
            confirmLabel = stringResource(R.string.emergency_action),
            onConfirm = {
                confirm = false
                viewModel.panicReset()
            },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
private fun EmergencyEntryRow(entry: JournalEntry, last: Boolean) {
    val commands = remember(entry.tweakId, entry.appliedAt) {
        entry.inverse.flatMap { action ->
            runCatching { Ops.shellCalls(action).map { it.render() } }
                .getOrElse { listOf("<unknown ${action.op}>") }
        }
    }
    val row: @Composable () -> Unit = {
        GroupRow(
            title = entry.name,
            description = stringResource(
                R.string.emergency_row_meta,
                entry.tweakId,
                entry.inverse.size,
            ),
            divider = !last,
            leading = {
                RowIcon(
                    Icons.Filled.Warning,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            content = {
                Text(
                    commands.joinToString("\n").take(600),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }
    row()
}
