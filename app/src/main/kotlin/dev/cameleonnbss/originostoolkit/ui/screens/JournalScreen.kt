package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.BackupCodec
import dev.cameleonnbss.originostoolkit.core.ConfigImportPreview
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.JournalActionFilter
import dev.cameleonnbss.originostoolkit.core.JournalExport
import dev.cameleonnbss.originostoolkit.core.JournalFilterState
import dev.cameleonnbss.originostoolkit.core.JournalPeriod
import dev.cameleonnbss.originostoolkit.core.JournalSearch
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.EmptyResultState
import dev.cameleonnbss.originostoolkit.ui.components.PanelCard
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import androidx.compose.material.icons.Icons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The dedicated modification screen.
 *
 * It is append-only and newest first. The revert journal in Settings answers
 * "what can I remove now"; this answers "what happened, in what order, and what
 * value did each step replace". Every row can be undone from its own inverse,
 * including a row that is no longer the latest change for that tweak.
 */
@Composable
fun JournalScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenTweaks: () -> Unit,
) {
    var picker by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var periodName by rememberSaveable { mutableStateOf(JournalPeriod.ALL.name) }
    var actionName by rememberSaveable { mutableStateOf(JournalActionFilter.ALL.name) }
    val period = JournalPeriod.fromName(periodName)
    val action = JournalActionFilter.fromName(actionName)
    val filter = JournalFilterState(query = query, period = period, action = action)
    val filtered = remember(state.history, query, period, action) {
        JournalSearch.filter(state.history, filter)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The document launcher is composed only after a tap. Registering it up
    // front made every preview/test without an ActivityResult owner fail, even
    // though most visits never export.
    var pendingExport by rememberSaveable { mutableStateOf<String?>(null) }
    pendingExport?.let { text ->
        val exportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(JournalExport.MIME_TYPE),
        ) { uri ->
            pendingExport = null
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val written = withContext(Dispatchers.IO) {
                    JournalExport.write(context, uri, text)
                }
                viewModel.note(
                    if (written) R.string.journal_export_ok else R.string.journal_export_failed,
                )
            }
        }
        LaunchedEffect(text) {
            exportLauncher.launch(JournalExport.suggestedName(System.currentTimeMillis()))
        }
    }

    if (state.history.isEmpty() && state.snapshots.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            EmptyResultState(
                title = stringResource(R.string.journal_empty_title),
                body = stringResource(R.string.journal_empty),
                primaryLabel = stringResource(R.string.journal_empty_action),
                onPrimary = onOpenTweaks,
                tag = "journal.empty",
            )
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize().testTag("journal.list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.snapshots.isNotEmpty()) {
            item {
                SafetyNetCard(
                    count = state.snapshots.size,
                    onOpen = { picker = true },
                )
            }
        }
        if (state.history.isNotEmpty()) {
            item {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.journal_search_hint),
                )
            }
            item {
                PillRow(
                    options = listOf(
                        JournalPeriod.TODAY.name to stringResource(R.string.journal_period_today),
                        JournalPeriod.WEEK.name to stringResource(R.string.journal_period_week),
                        JournalPeriod.ALL.name to stringResource(R.string.journal_period_all),
                    ),
                    selected = period.name,
                    onSelect = { id -> periodName = id ?: JournalPeriod.ALL.name },
                    allLabel = "",
                )
            }
            item {
                PillRow(
                    options = listOf(
                        JournalActionFilter.ALL.name to stringResource(R.string.journal_action_all),
                        JournalActionFilter.APPLIED.name to stringResource(R.string.journal_action_applied),
                        JournalActionFilter.REVERTED.name to stringResource(R.string.journal_action_reverted),
                        JournalActionFilter.UNDONE.name to stringResource(R.string.journal_action_undone),
                    ),
                    selected = action.name,
                    onSelect = { id -> actionName = id ?: JournalActionFilter.ALL.name },
                    allLabel = "",
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.journal_result_count, filtered.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            val filters = buildList {
                                if (query.isNotBlank()) add(query.trim())
                                if (period != JournalPeriod.ALL) {
                                    add(
                                        context.getString(
                                            when (period) {
                                                JournalPeriod.TODAY -> R.string.journal_period_today
                                                JournalPeriod.WEEK -> R.string.journal_period_week
                                                JournalPeriod.ALL -> R.string.journal_period_all
                                            },
                                        ),
                                    )
                                }
                                if (action != JournalActionFilter.ALL) {
                                    add(
                                        context.getString(
                                            when (action) {
                                                JournalActionFilter.ALL -> R.string.journal_action_all
                                                JournalActionFilter.APPLIED -> R.string.journal_action_applied
                                                JournalActionFilter.REVERTED -> R.string.journal_action_reverted
                                                JournalActionFilter.UNDONE -> R.string.journal_action_undone
                                            },
                                        ),
                                    )
                                }
                            }.joinToString(" · ").takeIf { it.isNotBlank() }
                            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                                .format(Date())
                            pendingExport = JournalExport.format(
                                context = context,
                                entries = filtered,
                                exportedAt = stamp,
                                filterSummary = filters,
                            )
                        },
                        modifier = Modifier.testTag("journal.export"),
                    ) {
                        Icon(
                            Icons.Filled.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.width(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.journal_export_action))
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.journal_history_caption),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.history.isNotEmpty() && filtered.isEmpty()) {
            item {
                EmptyResultState(
                    title = stringResource(R.string.journal_no_results_title),
                    body = stringResource(R.string.journal_no_results_body),
                    primaryLabel = stringResource(R.string.journal_clear_filters),
                    onPrimary = {
                        query = ""
                        periodName = JournalPeriod.ALL.name
                        actionName = JournalActionFilter.ALL.name
                    },
                    tag = "journal.no-results",
                )
            }
        }
        items(filtered, key = { it.id }) { entry ->
            JournalRow(
                entry = entry,
                canUndo = entry.undoActions.isNotEmpty() && state.canWrite,
                onUndo = { viewModel.undoModification(entry) },
            )
        }
    }

    if (picker) {
        SnapshotDialog(
            snapshots = state.snapshots,
            onDismiss = { picker = false },
            onRestore = { snapshot ->
                picker = false
                viewModel.restoreSnapshot(snapshot)
            },
        )
    }
}

/** The safety net is the first thing on the page, not a hidden menu. */
@Composable
private fun SafetyNetCard(count: Int, onOpen: () -> Unit) {
    PanelCard(Modifier.testTag("journal.safety")) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RowIcon(Icons.Filled.Restore)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.journal_safety_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                stringResource(R.string.journal_safety_body, count),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().testTag("journal.safety.restore"),
            ) { Text(stringResource(R.string.journal_restore_all)) }
        }
    }
}

@Composable
internal fun SnapshotDialog(
    snapshots: List<ConfigSnapshot>,
    onDismiss: () -> Unit,
    onRestore: (ConfigSnapshot) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.journal_snapshot_title)) },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.journal_snapshot_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                snapshots.forEach { snapshot ->
                    TextButton(
                        onClick = { onRestore(snapshot) },
                        modifier = Modifier.fillMaxWidth().testTag("journal.snapshot.${snapshot.id}"),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(snapshot.at.replace('T', ' '), style = MaterialTheme.typography.labelSmall)
                            Text(snapshot.label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(R.string.journal_snapshot_count, snapshot.entries.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
private fun JournalRow(
    entry: Modification,
    canUndo: Boolean,
    onUndo: () -> Unit,
) {
    PanelCard(Modifier.testTag("journal.entry.${entry.id}")) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(kindLabel(entry.kind)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    entry.at.replace('T', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                entry.tweakName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            ValueLine(label = stringResource(R.string.journal_old_value), value = entry.oldValue)
            ValueLine(label = stringResource(R.string.journal_new_value), value = entry.newValue)
            if (entry.undoActions.isEmpty()) {
                Text(
                    stringResource(R.string.journal_no_undo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal.undo.${entry.id}"),
                ) {
                    Text(stringResource(R.string.journal_undo_this))
                }
            }
        }
    }
}

@Composable
private fun ValueLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

private fun kindLabel(kind: ModificationKind): Int = when (kind) {
    ModificationKind.APPLY -> R.string.journal_kind_apply
    ModificationKind.REVERT -> R.string.journal_kind_revert
    ModificationKind.REAPPLY -> R.string.journal_kind_reapply
    ModificationKind.UNDO -> R.string.journal_kind_undo
    ModificationKind.RESTORE -> R.string.journal_kind_restore
}

/**
 * The report after an imported config: what the catalog knew, what it did not,
 * and what was ignored. It opens after the restore, never instead of it, so the
 * user sees the result of the action they confirmed.
 */
@Composable
fun ImportReportDialog(
    report: ConfigImportPreview,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.import_report_title)) },
        text = {
            if (!report.ok) {
                Text(stringResource(reasonText(report.reason)))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportLine(R.string.import_report_recognized, report.recognized)
                    ReportLine(R.string.import_report_unknown, report.unknown)
                    ReportLine(R.string.import_report_ignored, report.ignored)
                    if (report.skippedRows > 0) {
                        Text(
                            stringResource(R.string.import_report_skipped, report.skippedRows),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
private fun ReportLine(labelRes: Int, ids: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(labelRes, ids.size),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (ids.isNotEmpty()) {
            Text(
                ids.joinToString(", ") { it.ifBlank { "?" } },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun reasonText(reason: BackupCodec.Reason?): Int = when (reason) {
    BackupCodec.Reason.NOT_JSON -> R.string.backup_restore_not_json
    BackupCodec.Reason.TOO_NEW -> R.string.backup_restore_too_new
    BackupCodec.Reason.NOT_A_BACKUP, null -> R.string.backup_restore_not_ours
}
