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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState

enum class ShizukuNeed { NONE, START, PERMISSION }

/**
 * The three failures the user can actually meet while a command runs.
 *
 * They are separate because the next step differs: start Shizuku, reconnect a
 * helper that died, or grant the permission again. Showing one generic "Shizuku
 * failed" box made all three look like the same dead end.
 */
enum class ShizukuFailure { NOT_RUNNING, CONNECTION_LOST, REFUSED }

/** Recognises the runner's real error text without relying on one exact message. */
object ShizukuFailureDetector {
    fun detect(run: ConsoleRun): ShizukuFailure? {
        if (run.ok) return null
        val text = run.errorText.lowercase()
        return when {
            "helper died" in text ||
                "deadobject" in text ||
                ("binder" in text && ("died" in text || "dead" in text)) ->
                ShizukuFailure.CONNECTION_LOST
            "refused the call" in text ||
                "permission denial" in text ||
                "securityexception" in text ||
                "no longer authorised" in text ||
                "no longer authorized" in text ->
                ShizukuFailure.REFUSED
            "shizuku is not running" in text ||
                "not authorised yet" in text ||
                "not authorized yet" in text ->
                ShizukuFailure.NOT_RUNNING
            else -> null
        }
    }
}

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
 * reason is written in one sentence, the three steps are visible, and the user
 * can retry the connection, open Shizuku's settings, or read the in-app help.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShizukuEmptyState(
    state: ToolkitUiState,
    onRetry: () -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenShizukuSettings: (() -> Unit)? = null,
) {
    val need = ShizukuGate.need(state)
    if (need == ShizukuNeed.NONE) return
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    val permissionMissing = need == ShizukuNeed.PERMISSION
    val openSettings = onOpenShizukuSettings ?: {
        launchFailed = !ShizukuApp.open(context)
    }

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
                Button(
                    onClick = onRetry,
                    modifier = Modifier.testTag("shizuku.empty.retry"),
                ) {
                    Text(stringResource(R.string.shizuku_recovery_retry))
                }
                OutlinedButton(
                    onClick = openSettings,
                    modifier = Modifier.testTag("shizuku.empty.settings"),
                ) {
                    Text(stringResource(R.string.shizuku_recovery_open_settings))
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

/**
 * The recovery panel shown next to a command that lost or was refused Shizuku.
 *
 * It is attached to the failed run, not to the whole page: the command above it
 * stays readable, and both next steps are one tap away. It never blocks or
 * retries on its own, so the screen can not freeze on a dead binder.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShizukuFailureCard(
    failure: ShizukuFailure,
    command: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onOpenShizukuSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    val openSettings = onOpenShizukuSettings ?: {
        launchFailed = !ShizukuApp.open(context)
    }
    val title = when (failure) {
        ShizukuFailure.NOT_RUNNING -> R.string.shizuku_recovery_not_running_title
        ShizukuFailure.CONNECTION_LOST -> R.string.shizuku_recovery_lost_title
        ShizukuFailure.REFUSED -> R.string.shizuku_recovery_refused_title
    }
    val body = when (failure) {
        ShizukuFailure.NOT_RUNNING -> R.string.shizuku_recovery_not_running_body
        ShizukuFailure.CONNECTION_LOST -> R.string.shizuku_recovery_lost_body
        ShizukuFailure.REFUSED -> R.string.shizuku_recovery_refused_body
    }

    PanelCard(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            RowIcon(Icons.Filled.Memory, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("shizuku.failure.title"),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                command,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRetry,
                    enabled = enabled,
                    modifier = Modifier.testTag("shizuku.failure.retry"),
                ) {
                    Text(stringResource(R.string.shizuku_recovery_retry))
                }
                OutlinedButton(
                    onClick = openSettings,
                    modifier = Modifier.testTag("shizuku.failure.settings"),
                ) {
                    Text(stringResource(R.string.shizuku_recovery_open_settings))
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
