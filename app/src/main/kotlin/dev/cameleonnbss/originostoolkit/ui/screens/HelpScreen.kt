package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.CapabilityCard
import dev.cameleonnbss.originostoolkit.ui.components.SectionCard

/**
 * The access page: what works now, how to turn Shizuku on, and what still needs
 * it. It is reachable from Settings and from every disabled card, so a "needs
 * Shizuku" label always has a next step.
 */
@Composable
fun HelpScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenUrl: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.padding(start = 0.dp)) {
            Text(stringResource(R.string.help_back))
        }

        Text(
            stringResource(R.string.help_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CapabilityCard(state)

        SectionCard(title = stringResource(R.string.help_works_title)) {
            Text(stringResource(R.string.help_works_body), style = MaterialTheme.typography.bodyMedium)
        }

        SectionCard(title = stringResource(R.string.help_enable_title)) {
            // Separate steps by a small gap. At 2x they ran together into one
            // paragraph, which read as a wall of text rather than a sequence.
            Text(stringResource(R.string.help_enable_1), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.help_enable_2), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.help_enable_3), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.help_enable_4), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onOpenUrl("https://shizuku.rikka.app/guide/setup/") },
            ) { Text(stringResource(R.string.help_open_guide)) }
            if (state.shizuku.binderAlive && !state.shizuku.permissionGranted) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { viewModel.requestShizukuPermission() }) {
                    Text(stringResource(R.string.help_grant_shizuku))
                }
            }
        }

        SectionCard(title = stringResource(R.string.help_settings_title)) {
            Text(stringResource(R.string.help_settings_body), style = MaterialTheme.typography.bodyMedium)
            if (!state.writeSettingsGranted) {
                Spacer(Modifier.height(10.dp))
                Button(onClick = { viewModel.requestWriteSettings() }) {
                    Text(stringResource(R.string.prefs_action_grant))
                }
            }
        }

        SectionCard(title = stringResource(R.string.help_needs_title)) {
            Text(stringResource(R.string.help_needs_body), style = MaterialTheme.typography.bodyMedium)
        }

        SectionCard(title = stringResource(R.string.help_root_title)) {
            Text(stringResource(R.string.help_root_body), style = MaterialTheme.typography.bodyMedium)
        }

        Text(
            stringResource(R.string.help_network_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
