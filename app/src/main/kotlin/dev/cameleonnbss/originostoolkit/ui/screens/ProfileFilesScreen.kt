package dev.cameleonnbss.originostoolkit.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.ProfileFile
import dev.cameleonnbss.originostoolkit.core.ProfileFileCodec
import dev.cameleonnbss.originostoolkit.core.ProfileImport
import dev.cameleonnbss.originostoolkit.core.ProfileSkip
import dev.cameleonnbss.originostoolkit.core.ProfileSkipReason
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Profile files: one list of tweak ids, portable to another phone.
 *
 * Export writes a file that keeps every tweak, including the ones this phone
 * cannot run, because the target phone may have Shizuku. Import does the
 * opposite: it lists what will run here and what will be ignored, before the
 * Apply button is enabled.
 */
@Composable
fun ProfileFilesScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportPreview by remember { mutableStateOf<ProfileFile?>(null) }
    var exportText by remember { mutableStateOf<String?>(null) }
    var importPreview by remember { mutableStateOf<ProfileImport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    // The two document launchers are composed only after a tap. Registering
    // them up front made the whole page depend on an ActivityResult owner, so
    // the list could not even be shown in a preview or a test without one.
    var pendingCreate by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf(false) }

    fun onExportPicked(uri: Uri?) {
        val raw = exportText
        if (uri != null && raw != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { writeText(context, uri, raw) }
                note = if (ok) {
                    context.getString(R.string.profiles_exported, uri.lastPathSegment ?: "profile.json")
                } else {
                    context.getString(R.string.profiles_write_failed)
                }
            }
        }
        exportText = null
        pendingCreate = null
    }

    fun onImportPicked(uri: Uri?) {
        pendingImport = false
        if (uri == null) return
        scope.launch {
            val raw = withContext(Dispatchers.IO) { readText(context, uri) }
            if (raw == null) {
                error = context.getString(R.string.profiles_read_failed)
                return@launch
            }
            when (val decoded = ProfileFileCodec.decode(raw)) {
                is ProfileFileCodec.Result.Ok -> {
                    importPreview = ProfileFileCodec.resolve(
                        decoded.profile,
                        state.catalog,
                        state::canRun,
                    )
                    error = null
                }
                is ProfileFileCodec.Result.Failed -> {
                    error = context.getString(
                        when (decoded.reason) {
                            ProfileFileCodec.Reason.NOT_JSON -> R.string.profiles_error_not_json
                            ProfileFileCodec.Reason.NOT_A_PROFILE -> R.string.profiles_error_not_profile
                            ProfileFileCodec.Reason.TOO_NEW -> R.string.profiles_error_too_new
                            ProfileFileCodec.Reason.NO_TWEAKS -> R.string.profiles_error_no_tweaks
                        },
                    )
                }
            }
        }
    }

    pendingCreate?.let { name ->
        CreateProfileDocument(name, ::onExportPicked)
    }
    if (pendingImport) {
        OpenProfileDocument(::onImportPicked)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.profiles_back)) }
        Text(
            stringResource(R.string.profiles_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // An import keeps the tweaks this phone can run and lists the rest. Say
        // that up front when the missing piece is Shizuku.
        ShizukuEmptyState(state = state, onOpenHelp = onOpenHelp)

        SectionGroup(title = stringResource(R.string.profiles_section_export)) {
            state.catalog.profiles.forEachIndexed { index, profile ->
                val file = ProfileFileCodec.build(profile, state.catalog, state::canRun)
                val row: @Composable () -> Unit = {
                    GroupRow(
                        title = profile.name,
                        description = stringResource(
                            R.string.profiles_export_meta,
                            profile.blurb,
                            file.tweakIds.size,
                            file.skipped.size,
                        ),
                        divider = index != state.catalog.profiles.lastIndex,
                        trailing = {
                            TextButton(
                                onClick = {
                                    exportPreview = file
                                    exportText = ProfileFileCodec.encode(file)
                                },
                            ) { Text(stringResource(R.string.profiles_export)) }
                        },
                    )
                }
                row()
            }
        }

        SectionGroup(title = stringResource(R.string.profiles_section_import)) {
            GroupRowLast(
                title = stringResource(R.string.profiles_import),
                description = stringResource(R.string.profiles_import_desc),
                leading = { RowIcon(Icons.Filled.FileUpload) },
                trailing = {
                    TextButton(onClick = { pendingImport = true }) {
                        Text(stringResource(R.string.profiles_choose))
                    }
                },
            )
        }

        if (note != null) {
            Text(
                note.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (error != null) {
            Text(
                error.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    exportPreview?.let { file ->
        ProfileReportDialog(
            title = stringResource(R.string.profiles_export_title, file.name),
            body = stringResource(R.string.profiles_export_body, file.tweakIds.size),
            included = file.tweakIds.map { state.catalog.tweak(it)?.name ?: it },
            skipped = file.skipped,
            note = if (file.skipped.isEmpty()) {
                null
            } else {
                stringResource(R.string.profiles_export_note)
            },
            confirmLabel = stringResource(R.string.profiles_save_file),
            confirmEnabled = true,
            onConfirm = {
                exportPreview = null
                pendingCreate = "originos-${file.profileId}.json"
            },
            onDismiss = {
                exportPreview = null
                exportText = null
            },
        )
    }

    importPreview?.let { imported ->
        ProfileReportDialog(
            title = stringResource(R.string.profiles_import_title, imported.name),
            body = if (imported.accepted.isEmpty()) {
                stringResource(R.string.profiles_import_none)
            } else {
                stringResource(R.string.profiles_import_body, imported.accepted.size)
            },
            included = imported.accepted.map { it.name },
            skipped = imported.skipped,
            danger = imported.accepted.mapNotNull { tweak ->
                if (!DangerCopy.requiresConfirmation(tweak)) return@mapNotNull null
                val warning = DangerCopy.warningRes(tweak.id)?.let(context::getString)
                    ?: tweak.danger?.warning.orEmpty()
                "${tweak.name}: $warning"
            },
            note = null,
            confirmLabel = stringResource(R.string.profiles_import_apply, imported.accepted.size),
            confirmEnabled = imported.accepted.isNotEmpty(),
            onConfirm = {
                importPreview = null
                viewModel.applyIds(imported.accepted.map { it.id })
            },
            onDismiss = { importPreview = null },
        )
    }
}

/**
 * The honest report shown before a file is written or applied.
 *
 * `included` and `skipped` are separate lists, never one count: a profile that
 * would silently lose its Shizuku tweaks is exactly the failure this screen
 * exists to prevent.
 */
@Composable
fun ProfileReportDialog(
    title: String,
    body: String,
    included: List<String>,
    skipped: List<ProfileSkip>,
    danger: List<String> = emptyList(),
    note: String?,
    confirmLabel: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(end = 4.dp),
            ) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
                if (included.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.profiles_included, included.size),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    included.forEach { name ->
                        Text("• $name", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (danger.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.profiles_danger_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    danger.forEach { warning ->
                        Text(
                            "• $warning",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.profiles_danger_recovery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (skipped.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.profiles_skipped, skipped.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    skipped.forEach { entry ->
                        Text(
                            "• ${entry.name} — ${reasonText(entry.reason)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (note != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.comp_cancel))
            }
        },
    )
}

@Composable
private fun reasonText(reason: ProfileSkipReason): String = stringResource(
    when (reason) {
        ProfileSkipReason.NOT_IN_CATALOG -> R.string.profiles_reason_not_in_catalog
        ProfileSkipReason.NEEDS_ACCESS -> R.string.profiles_reason_needs_access
    },
)

@Composable
private fun CreateProfileDocument(suggestedName: String, onResult: (Uri?) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
        onResult,
    )
    LaunchedEffect(suggestedName) { launcher.launch(suggestedName) }
}

@Composable
private fun OpenProfileDocument(onResult: (Uri?) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
        onResult,
    )
    LaunchedEffect(Unit) { launcher.launch(arrayOf("application/json", "text/plain")) }
}

private fun writeText(context: android.content.Context, uri: Uri, text: String): Boolean =
    runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
        } != null
    }.getOrDefault(false)

private fun readText(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
}.getOrNull()
