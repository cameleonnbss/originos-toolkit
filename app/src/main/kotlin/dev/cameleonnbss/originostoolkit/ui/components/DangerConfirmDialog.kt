package dev.cameleonnbss.originostoolkit.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.model.Tweak

/**
 * The last screen before a tweak that can make the phone hard to use.
 *
 * It names both halves explicitly: what can go wrong, and the route back. The
 * generic command preview answers "what will run"; this dialog answers "what do
 * I do if it goes wrong", which is the question that matters for a dangerous
 * setting.
 */
@Composable
fun DangerConfirmDialog(
    tweak: Tweak,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!DangerCopy.requiresConfirmation(tweak)) return
    val warning = DangerCopy.warningRes(tweak.id)?.let { stringResource(it) }
        ?: tweak.danger?.warning
        ?: stringResource(R.string.danger_default_warning, tweak.name)
    val recovery = DangerCopy.recoveryRes(tweak.id)?.let { stringResource(it) }
        ?: tweak.danger?.recovery
        ?: stringResource(R.string.danger_default_recovery)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(stringResource(R.string.danger_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tweak.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(
                        if (tweak.reversible) {
                            R.string.danger_caption
                        } else {
                            R.string.danger_caption_irreversible
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.danger_warning_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(warning, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.danger_recovery_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(recovery, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.danger_apply),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.comp_cancel))
            }
        },
    )
}
