package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.FirstStepsProgress
import dev.cameleonnbss.originostoolkit.ui.components.PanelCard
import dev.cameleonnbss.originostoolkit.ui.theme.okColor

/**
 * Three real next steps, each with the state read from the phone.
 *
 * It is not a carousel: the page stays until the user closes it or finishes the
 * three steps, and About can always open it again. The buttons go to the system
 * permission screen, the Shizuku guide and the tweak list, not to a tutorial.
 */
@Composable
fun FirstStepsScreen(
    progress: FirstStepsProgress,
    onOpenHelp: () -> Unit,
    onRetryHelper: () -> Unit,
    onRequestSettings: () -> Unit,
    onOpenTweaks: () -> Unit,
    onClose: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("firststeps.root"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.firststeps_intro),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.firststeps_progress, progress.doneCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item {
            PanelCard(Modifier.testTag("firststeps.what")) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        stringResource(R.string.firststeps_what_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(R.string.firststeps_what_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.firststeps_order),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            StepCard(
                tag = "helper",
                number = 1,
                title = stringResource(R.string.firststeps_helper_title),
                body = stringResource(R.string.firststeps_helper_body),
                done = progress.helperReady,
                primaryLabel = stringResource(R.string.firststeps_helper_action),
                onPrimary = onOpenHelp,
                secondaryLabel = if (progress.helperReady) {
                    null
                } else {
                    stringResource(R.string.firststeps_helper_retry)
                },
                onSecondary = onRetryHelper,
            )
        }

        item {
            StepCard(
                tag = "permission",
                number = 2,
                title = stringResource(R.string.firststeps_permission_title),
                body = stringResource(R.string.firststeps_permission_body),
                done = progress.permissionReady,
                primaryLabel = stringResource(R.string.firststeps_permission_action),
                onPrimary = onRequestSettings,
            )
        }

        item {
            StepCard(
                tag = "tweak",
                number = 3,
                title = stringResource(R.string.firststeps_tweak_title),
                body = stringResource(R.string.firststeps_tweak_body),
                done = progress.firstTweakApplied,
                primaryLabel = stringResource(R.string.firststeps_tweak_action),
                onPrimary = onOpenTweaks,
            )
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.weight(1f).testTag("firststeps.later"),
                ) {
                    Text(stringResource(R.string.firststeps_later))
                }
                if (progress.complete) {
                    Button(
                        onClick = onClose,
                        modifier = Modifier.weight(1f).testTag("firststeps.finish"),
                    ) {
                        Text(stringResource(R.string.firststeps_finish))
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCard(
    tag: String,
    number: Int,
    title: String,
    body: String,
    done: Boolean,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    PanelCard(Modifier.testTag("firststeps.step.$tag")) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (done) okColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "$number. $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(
                    if (done) R.string.firststeps_state_done else R.string.firststeps_state_todo,
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (done) okColor() else MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("firststeps.state.$tag"),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPrimary,
                    modifier = Modifier.weight(1f).testTag("firststeps.action.$tag"),
                ) { Text(primaryLabel) }
                if (secondaryLabel != null) {
                    TextButton(
                        onClick = onSecondary,
                        modifier = Modifier.testTag("firststeps.retry.$tag"),
                    ) { Text(secondaryLabel) }
                }
            }
        }
    }
}
