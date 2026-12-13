package dev.cameleonnbss.originostoolkit.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState

enum class ShizukuNeed { NONE, START, PERMISSION }

/** The one decision behind every Shizuku empty state. */
object ShizukuGate {
    fun need(state: ToolkitUiState): ShizukuNeed = when {
        state.shizuku.ready -> ShizukuNeed.NONE
        state.shizuku.binderAlive -> ShizukuNeed.PERMISSION
        else -> ShizukuNeed.START
    }
}

/** Where Shizuku lives, and where to send someone who does not have it yet. */
object ShizukuApp {
    const val PACKAGE = "moe.shizuku.privileged.api"
    const val GUIDE_URL = "https://shizuku.rikka.app/guide/setup/"

    /**
     * Opens Shizuku's own screen, the Play Store page, or the setup guide.
     *
     * A phone without Shizuku must still get a next step: the guide is the only
     * target that always exists. Nothing here throws.
     */
    fun open(context: Context): Boolean {
        val intents = listOfNotNull(
            context.packageManager.getLaunchIntentForPackage(PACKAGE),
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$PACKAGE"),
            ),
            Intent(Intent.ACTION_VIEW, Uri.parse(GUIDE_URL)),
        )
        for (intent in intents) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: ActivityNotFoundException) {
                // Try the next target.
            } catch (_: SecurityException) {
                // Try the next target.
            }
        }
        return false
    }
}

/**
 * The explicit state a screen shows when its system actions need Shizuku.
 *
 * It is a panel, not a blank page: the rest of the screen stays usable, the
 * reason is written in one sentence, the three steps are visible, and the first
 * button opens Shizuku itself. The second opens the in-app help for someone who
 * has not installed it yet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShizukuEmptyState(
    state: ToolkitUiState,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val need = ShizukuGate.need(state)
    if (need == ShizukuNeed.NONE) return
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    val permissionMissing = need == ShizukuNeed.PERMISSION

    SectionGroup(
        title = stringResource(R.string.shizuku_empty_section),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp)) {
            RowIcon(Icons.Filled.Memory, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(
                    if (permissionMissing) {
                        R.string.shizuku_empty_permission_title
                    } else {
                        R.string.shizuku_empty_title
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(
                    if (permissionMissing) {
                        R.string.shizuku_empty_permission_body
                    } else {
                        R.string.shizuku_empty_body
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!permissionMissing) {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.shizuku_empty_steps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { launchFailed = !ShizukuApp.open(context) }) {
                    Text(stringResource(R.string.shizuku_empty_open))
                }
                OutlinedButton(onClick = onOpenHelp) {
                    Text(stringResource(R.string.shizuku_empty_help))
                }
            }
            if (launchFailed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    ShizukuApp.GUIDE_URL,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
