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
 * The same warning as [DangerConfirmDialog], for a whole profile.
 *
 * A profile can bundle a risky tweak even when every row is safe on its own.
 * The dashboard used to apply it in one tap, so this lists each risky entry by
 * name, with its warning and its way back, before the profile runs.
 */
@Composable
fun DangerProfileDialog(
    profileName: String,
    tweaks: List<Tweak>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (tweaks.isEmpty()) return
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(stringResource(R.string.danger_profile_title, profileName)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.danger_profile_body, tweaks.size),
                    style = MaterialTheme.typography.bodyMedium,
                )
                tweaks.forEach { tweak ->
                    Spacer(Modifier.height(10.dp))
                    Text(tweak.name, style = MaterialTheme.typography.titleSmall)
                    val warning = DangerCopy.warningRes(tweak.id)?.let { stringResource(it) }
                        ?: tweak.danger?.warning.orEmpty()
                    val recovery = DangerCopy.recoveryRes(tweak.id)?.let { stringResource(it) }
                        ?: tweak.danger?.recovery.orEmpty()
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.danger_recovery_label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(recovery, style = MaterialTheme.typography.bodySmall)
                }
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
