package dev.cameleonnbss.originostoolkit.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.SupportReason
import dev.cameleonnbss.originostoolkit.core.SupportState
import dev.cameleonnbss.originostoolkit.core.TweakSupport
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.ui.theme.neutralColor
import dev.cameleonnbss.originostoolkit.ui.theme.okColor

/** "Fonctionne", "À vérifier" or "Non pris en charge", then one sentence why. */
@Composable
fun CompatibilityLine(
    support: TweakSupport,
    modifier: Modifier = Modifier,
    showReason: Boolean = true,
) {
    val color = supportColor(support.state)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            stringResource(supportLabelRes(support.state)),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
        if (showReason) {
            Text(
                supportReasonText(support.reason),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun supportColor(state: SupportState): Color = when (state) {
    SupportState.WORKS -> okColor()
    SupportState.VERIFY -> neutralColor()
    SupportState.UNSUPPORTED -> MaterialTheme.colorScheme.error
}

@StringRes
fun supportLabelRes(state: SupportState): Int = when (state) {
    SupportState.WORKS -> R.string.compat_state_works
    SupportState.VERIFY -> R.string.compat_state_verify
    SupportState.UNSUPPORTED -> R.string.compat_state_unsupported
}

@Composable
fun supportReasonText(reason: SupportReason): String = stringResource(
    when (reason) {
        SupportReason.READY -> R.string.compat_reason_ready
        SupportReason.NOT_VERIFIED -> R.string.compat_reason_not_verified
        SupportReason.HELPER_MISSING -> R.string.compat_reason_helper
        SupportReason.SETTINGS_MISSING -> R.string.compat_reason_settings
        SupportReason.NOT_VIVO -> R.string.compat_reason_not_vivo
        SupportReason.ORIGINOS_UNKNOWN -> R.string.compat_reason_version_unknown
        SupportReason.VERSION_NOT_LISTED -> R.string.compat_reason_version_not_listed
        SupportReason.ANDROID_TOO_OLD -> R.string.compat_reason_android_old
    },
)

/**
 * The extra stop before a tweak the phone is not meant to run.
 *
 * It is deliberately separate from the danger dialog: a tweak can be unsupported
 * without being risky, and the user must see both facts when both are true.
 */
@Composable
fun UnsupportedConfirmDialog(
    tweak: Tweak,
    support: TweakSupport,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("tweak.unsupported.dialog"),
        icon = {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(stringResource(R.string.compat_warning_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tweak.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    supportReasonText(support.reason),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.compat_warning_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("tweak.unsupported.confirm"),
            ) {
                Text(
                    stringResource(R.string.compat_warning_apply),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("tweak.unsupported.cancel"),
            ) { Text(stringResource(R.string.comp_cancel)) }
        },
    )
}
