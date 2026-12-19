package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.HelperStartMethod
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.theme.neutralColor
import dev.cameleonnbss.originostoolkit.ui.theme.stateColor

/**
 * The support page: what the helper is, what it may do, and the exact versions.
 *
 * Every value is read when the page opens. The copy button uses the same report
 * as Settings → Maintenance, so there is one diagnostic text, not two.
 */
@Composable
fun DiagnosticScreen(
    status: DiagnosticStatus,
    report: () -> String,
    onReconnect: () -> Unit,
) {
    val context = LocalContext.current
    var copyResult by rememberSaveable { mutableStateOf<Boolean?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(R.string.diag_screen_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionGroup(title = stringResource(R.string.diag_helper_group)) {
            GroupRow(
                title = stringResource(R.string.diag_helper_status),
                leading = { RowIcon(Icons.Filled.Build) },
                trailing = {
                    StatusPill(
                        text = when {
                            status.helperReady -> stringResource(R.string.diag_helper_connected)
                            status.helperConnected -> stringResource(R.string.diag_helper_no_permission)
                            else -> stringResource(R.string.diag_helper_absent)
                        },
                        good = status.helperReady,
                    )
                },
                modifier = Modifier.testTag("diag.helper.status"),
            )
            GroupRow(
                title = stringResource(R.string.diag_helper_version),
                trailing = {
                    Text(
                        status.helperVersion?.let { "Shizuku $it" }
                            ?: stringResource(R.string.diag_helper_version_missing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.testTag("diag.helper.version"),
            )
            GroupRow(
                title = stringResource(R.string.diag_helper_method),
                trailing = {
                    Text(
                        startMethodLabel(status.startMethod),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.testTag("diag.helper.method"),
            )
            if (status.helperError != null) {
                GroupRow(
                    title = stringResource(R.string.diag_helper_error),
                    description = status.helperError,
                    divider = false,
                    leading = { RowIcon(Icons.Filled.Info) },
                    modifier = Modifier.testTag("diag.helper.error"),
                )
            }
            Column(
                Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp),
            ) {
                OutlinedButton(
                    onClick = onReconnect,
                    modifier = Modifier.fillMaxWidth().testTag("diag.reconnect"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.diag_action_reconnect))
                }
            }
        }

        SectionGroup(title = stringResource(R.string.diag_permissions_group)) {
            PermissionRow(
                title = stringResource(R.string.diag_perm_settings),
                granted = status.permissions.writeSettings || status.writeSettingsGranted,
            )
            PermissionRow(
                title = stringResource(R.string.diag_perm_usage),
                granted = status.permissions.usageAccess,
            )
            PermissionRow(
                title = stringResource(R.string.diag_perm_overlay),
                granted = status.permissions.overlay,
            )
            PermissionRow(
                title = stringResource(R.string.diag_perm_notifications),
                granted = status.permissions.notificationAccess,
                last = true,
            )
        }

        SectionGroup(title = stringResource(R.string.diag_versions_group)) {
            GroupRow(
                title = stringResource(R.string.diag_app_version),
                leading = { RowIcon(Icons.Filled.Info) },
                trailing = {
                    Text(
                        "${status.appVersion} (${status.appVersionCode})",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                modifier = Modifier.testTag("diag.version.app"),
            )
            GroupRowLast(
                title = stringResource(R.string.diag_android_version),
                leading = { RowIcon(Icons.Filled.PhoneAndroid) },
                trailing = {
                    Text(
                        "${status.androidRelease} (SDK ${status.sdk})",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                modifier = Modifier.testTag("diag.version.android"),
            )
        }

        SectionGroup(title = stringResource(R.string.diag_report_group)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        copyResult = runCatching {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                                ?: return@runCatching false
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    context.getString(R.string.diag_screen_title),
                                    report(),
                                ),
                            )
                            true
                        }.getOrDefault(false)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("diag.copy"),
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.diag_copy))
                }
                copyResult?.let { ok ->
                    Text(
                        stringResource(
                            if (ok) R.string.diag_copy_ok else R.string.diag_copy_failed,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) stateColor(true) else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, last: Boolean = false) {
    val row: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = if (granted) stateColor(true) else neutralColor(),
                modifier = Modifier.padding(end = 10.dp),
            ) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(5.dp).height(14.dp),
                )
            }
            Text(
                stringResource(if (granted) R.string.diag_granted else R.string.diag_denied),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (granted) stateColor(true) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (last) {
        GroupRowLast(title = title, trailing = row)
    } else {
        GroupRow(title = title, trailing = row)
    }
}

@Composable
private fun StatusPill(text: String, good: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (good) stateColor(true).copy(alpha = 0.16f) else neutralColor().copy(alpha = 0.16f),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (good) stateColor(true) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun startMethodLabel(method: HelperStartMethod): String = stringResource(
    when (method) {
        HelperStartMethod.NONE -> R.string.diag_method_none
        HelperStartMethod.ROOT -> R.string.diag_method_root
        HelperStartMethod.ADB_OR_WIRELESS -> R.string.diag_method_adb
        HelperStartMethod.UNKNOWN -> R.string.diag_method_unknown
    },
)
