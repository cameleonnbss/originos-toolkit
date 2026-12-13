package dev.cameleonnbss.originostoolkit.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.theme.neutralColor
import dev.cameleonnbss.originostoolkit.ui.theme.okColor

/**
 * What this phone actually allows, at the top of Settings.
 *
 * Three facts, each read from the device rather than remembered: Shizuku's
 * state, whether a root install is present (the app never uses it), and the
 * Android/vendor pair. The help row opens the page that explains how to change
 * the first one.
 */
@Composable
fun CapabilityCard(
    state: ToolkitUiState,
    onOpenHelp: (() -> Unit)? = null,
) {
    SectionGroup(
        title = stringResource(R.string.cap_section_title),
        caption = stringResource(R.string.cap_section_caption),
    ) {
        GroupRow(
            title = stringResource(R.string.cap_shizuku),
            description = when {
                state.shizuku.ready -> stringResource(R.string.cap_shizuku_ready)
                state.shizuku.binderAlive -> stringResource(R.string.cap_shizuku_permission)
                else -> stringResource(R.string.cap_shizuku_off)
            },
            leading = { RowIcon(Icons.Filled.Memory) },
            trailing = {
                Badge(
                    text = stringResource(
                        if (state.shizuku.ready) R.string.cap_badge_ready else R.string.cap_badge_off,
                    ),
                    color = if (state.shizuku.ready) okColor() else MaterialTheme.colorScheme.error,
                )
            },
        )
        GroupRow(
            title = stringResource(R.string.cap_root),
            description = stringResource(
                if (state.rootAvailable) {
                    R.string.cap_root_detected_note
                } else {
                    R.string.cap_root_absent_note
                },
            ),
            leading = { RowIcon(Icons.Filled.Memory, tint = neutralColor()) },
            trailing = {
                Badge(
                    text = stringResource(
                        if (state.rootAvailable) {
                            R.string.cap_root_detected
                        } else {
                            R.string.cap_root_absent
                        },
                    ),
                    color = neutralColor(),
                )
            },
        )
        val snapshot = state.snapshot
        if (snapshot == null) {
            GroupRow(
                title = stringResource(R.string.cap_android),
                description = stringResource(R.string.cap_reading),
                leading = { RowIcon(Icons.Filled.PhoneAndroid) },
                divider = onOpenHelp != null,
            )
        } else {
            GroupRow(
                title = stringResource(R.string.cap_android),
                description = stringResource(
                    R.string.cap_device_value,
                    snapshot.manufacturer,
                    snapshot.model,
                ),
                leading = { RowIcon(Icons.Filled.PhoneAndroid) },
                trailing = {
                    Text(
                        stringResource(R.string.cap_android_value, snapshot.androidRelease, snapshot.sdk),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                divider = onOpenHelp != null,
            )
        }
        if (onOpenHelp != null) {
            GroupRowLast(
                title = stringResource(R.string.cap_help_row),
                description = stringResource(R.string.cap_help_desc),
                leading = { RowIcon(Icons.Filled.Info) },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onOpenHelp) {
                            Text(stringResource(R.string.cap_action_help))
                        }
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                onClick = onOpenHelp,
            )
        }
    }
}
