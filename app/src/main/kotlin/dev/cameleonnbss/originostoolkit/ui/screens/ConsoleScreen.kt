package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.ConsoleRun
import dev.cameleonnbss.originostoolkit.core.formatDuration
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuApp
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuFailure
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuFailureCard
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuFailureDetector
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The in-app console.
 *
 * The toolkit already runs shell commands — the whole point of the app — but it
 * only ran the ones in its catalog. This exposes the same runner directly, so
 * a command from a guide (`settings get system peak_refresh_rate`, `pm list
 * packages -3`, `dumpsys SurfaceFlinger --list`) can be tried without a PC and
 * without leaving the app.
 *
 * The output is honest about the runner: with Shizuku up it is uid 2000, and
 * without it the app's own uid, where most `pm` and `settings put` calls will be
 * refused. The badge above the field says which one is in force.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsoleScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenUrl: (String) -> Unit,
    onOpenHelp: () -> Unit,
) {
    // A rotation or a look change recreates the activity: keep the command
    // being typed instead of clearing the field under the user.
    var command by rememberSaveable { mutableStateOf("") }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val lastRun = state.console.lastOrNull()
    // The empty state already explains a Shizuku that is simply off. This panel
    // is for the two failures that happen while a command is in flight.
    val lastFailure = lastRun?.let(ShizukuFailureDetector::detect)
        ?.takeUnless { it == ShizukuFailure.NOT_RUNNING }
    // One rule for every way to send: a blank command is a no-op, and a command
    // sent while another unit of work owns the shell is silently dropped by
    // the ViewModel. Disable the controls instead of swallowing the tap.
    val canSend = command.isNotBlank() && !state.busy
    val send: () -> Unit = {
        if (canSend) {
            viewModel.runConsoleCommand(command)
            command = ""
        }
    }

    val openSystem: (Intent) -> Unit = { intent ->
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ShizukuEmptyState(
            state = state,
            onRetry = { viewModel.retryShizuku() },
            onOpenHelp = onOpenHelp,
        )

        SectionGroup(
            title = stringResource(R.string.console_section_shell),
            caption = stringResource(
                if (state.shizuku.ready) {
                    R.string.console_shell_caption_root
                } else {
                    R.string.console_shell_caption_app
                },
            ),
        ) {
            Column(Modifier.padding(16.dp)) {
                // The field stays usable: reads work as this app. The badge and
                // the link sit above it so a failed write is explained before
                // the command, not only after it.
                if (!state.shizuku.ready) {
                    // Stack the badge and the link. Side by side at 2x, the
                    // button had no weight and its label was squeezed into a
                    // one-character column that ran over the header.
                    Badge(
                        stringResource(R.string.comp_badge_needs_shizuku),
                        MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(2.dp))
                    InlineLink(
                        text = stringResource(R.string.access_help_shizuku),
                        onClick = onOpenHelp,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                // The field takes its own line and the button sits below it. A
                // side-by-side Row at 1.5x font left the field about one glyph
                // wide, which is where its placeholder and the button met.
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("console.command"),
                    singleLine = true,
                    // A placeholder disappears once the field has text, which
                    // leaves TalkBack with an unnamed edit box. The label stays.
                    label = { Text(stringResource(R.string.console_command_label)) },
                    placeholder = {
                        Text(stringResource(R.string.console_placeholder))
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { send() }),
                    trailingIcon = {
                        IconButton(
                            onClick = send,
                            enabled = canSend,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.console_run),
                            )
                        }
                    },
                    shape = MaterialTheme.shapes.small,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = send,
                        enabled = canSend,
                        modifier = Modifier.testTag("console.run"),
                    ) { Text(stringResource(R.string.console_run)) }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.console_common),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QUICK_COMMANDS.forEachIndexed { index, quick ->
                        TextButton(
                            onClick = { viewModel.runConsoleCommand(quick) },
                            enabled = !state.busy,
                            modifier = Modifier.testTag("console.quick.$index"),
                        ) {
                            Text(
                                // A shell token has no spaces to break at. At 2x
                                // font `peak_refresh_rate` was wider than the
                                // card and both ends were clipped; a zero-width
                                // space after each separator lets it wrap while
                                // the command that runs stays byte-identical.
                                breakableCommand(quick),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }

        SectionGroup(
            title = stringResource(R.string.console_transcript),
            caption = stringResource(R.string.console_transcript_caption),
            modifier = Modifier.testTag("console.history"),
        ) {
            if (state.console.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(stringResource(R.string.console_empty))
                }
            } else {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    state.console.forEachIndexed { index, entry ->
                        ConsoleBlock(
                            entry = entry,
                            index = index,
                            divider = index != state.console.lastIndex,
                            canUseShell = state.shizuku.ready,
                            onReuse = { command = it },
                        )
                    }
                    if (lastFailure != null) {
                        Spacer(Modifier.height(8.dp))
                        ShizukuFailureCard(
                            failure = lastFailure,
                            command = lastRun.command,
                            onRetry = { viewModel.retryConsoleCommand(lastRun.command) },
                            enabled = !state.busy,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TextButton(
                            onClick = { confirmClear = true },
                            modifier = Modifier.testTag("console.clear"),
                        ) {
                            Text(stringResource(R.string.console_clear))
                        }
                        Badge(
                            stringResource(
                                if (state.shizuku.ready) {
                                    R.string.console_badge_shell
                                } else {
                                    R.string.console_badge_app
                                },
                            ),
                            if (state.shizuku.ready) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }

        SectionGroup(
            title = stringResource(R.string.console_dev_section),
            caption = stringResource(R.string.console_dev_caption),
        ) {
            GroupRow(
                title = stringResource(R.string.console_dev_row),
                description = stringResource(R.string.console_dev_row_desc),
                leading = { RowIcon(Icons.Filled.DeveloperMode) },
                onClick = { openSystem(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) },
            )
            GroupRow(
                title = stringResource(R.string.console_wireless),
                description = stringResource(R.string.console_wireless_desc),
                leading = { RowIcon(Icons.Filled.Wifi) },
                onClick = { openSystem(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) },
            )
            GroupRowLast(
                title = stringResource(R.string.console_shizuku),
                description = stringResource(R.string.console_shizuku_desc),
                leading = { RowIcon(Icons.Filled.Memory) },
                onClick = {
                    val opened = runCatching {
                        context.startActivity(
                            context.packageManager
                                .getLaunchIntentForPackage(ShizukuApp.PACKAGE)
                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                ?: throw ActivityNotFoundException(),
                        )
                    }.isSuccess
                    if (!opened) onOpenUrl("https://shizuku.rikka.app/guide/setup/")
                },
            )
        }

        SectionGroup(
            title = stringResource(R.string.console_next),
            caption = stringResource(R.string.console_next_caption),
        ) {
            GroupRowLast(
                title = stringResource(R.string.console_next_row),
                description = stringResource(R.string.console_next_desc),
                leading = { RowIcon(Icons.Filled.Search) },
                trailing = {
                    Text(
                        stringResource(R.string.console_docs),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = { onOpenUrl("https://github.com/cameleonnbss/originos-toolkit/blob/main/docs/FPS.md") },
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    if (confirmClear) {
        ConsoleClearDialog(
            count = state.console.size,
            onConfirm = {
                confirmClear = false
                viewModel.clearConsole()
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun ConsoleBlock(
    entry: ConsoleRun,
    index: Int,
    divider: Boolean,
    canUseShell: Boolean,
    onReuse: (String) -> Unit,
) {
    val time = remember(entry.atMillis) {
        if (entry.atMillis <= 0L) {
            ""
        } else {
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.atMillis))
        }
    }
    // Each part is resolved before it is joined: `stringResource` is a
    // composable call, and building the line inside a plain lambda hid that.
    val codeLabel = stringResource(R.string.console_exit_code, entry.exitCode)
    val durationLabel = stringResource(R.string.console_duration, formatDuration(entry.durationMs))
    val timeLabel = if (time.isEmpty()) null else stringResource(R.string.console_time, time)
    val status = listOfNotNull(codeLabel, durationLabel, timeLabel).joinToString(" · ")
    val reuseLabel = stringResource(R.string.console_reuse)

    Column(
        Modifier
            .fillMaxWidth()
            .testTag("console.entry.$index")
            .padding(vertical = 8.dp),
    ) {
        // Tapping the command puts it back in the field. A console history is
        // only consultable if a past command can be run again without retyping.
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = reuseLabel) {
                    onReuse(entry.command)
                },
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                if (entry.ok) "✓" else "✗",
                style = MaterialTheme.typography.bodySmall,
                color = if (entry.ok) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                // The stored command is byte-identical; only its rendering gets
                // break opportunities, so a long token wraps instead of being
                // cut in the middle at 2x.
                breakableCommand(entry.command),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            status,
            style = MaterialTheme.typography.labelSmall,
            color = if (entry.ok) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            },
            modifier = Modifier.testTag("console.entry.status.$index"),
        )

        if (entry.stdout.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            ConsoleOutput(entry.stdout)
        }
        if (entry.stderr.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.console_error_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            ConsoleOutput(entry.stderr, error = true)
        }
        if (entry.stdout.isBlank() && entry.stderr.isBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (entry.ok) {
                    stringResource(R.string.console_no_output)
                } else {
                    stringResource(R.string.console_failure_no_output, entry.exitCode)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (entry.ok) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
        // The command failed for lack of a shell user. Say so next to this
        // result instead of prefixing every stored output with an English line.
        if (!entry.ok && !canUseShell) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.console_needs_shell),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (divider) {
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}

/** One stream, in the monospace block that makes spaces and IDs readable. */
@Composable
private fun ConsoleOutput(text: String, error: Boolean = false) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                if (error) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                RoundedCornerShape(10.dp),
            )
            .padding(10.dp),
    ) {
        Text(
            text.take(6000),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (error) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** Presets that are safe to run read-only on every build, Shizuku or not. */
private fun breakableCommand(command: String): String = buildString(command.length + 8) {
    command.forEach { character ->
        append(character)
        if (character == '.' || character == '_' || character == '/' || character == '-') {
            append('\u200B')
        }
    }
}

private val QUICK_COMMANDS = listOf(
    "getprop ro.vivo.os.version",
    "settings get system peak_refresh_rate",
    "settings get global window_animation_scale",
    "wm size",
    "wm density",
    "pm list packages -3",
    "dumpsys SurfaceFlinger --list",
)

/**
 * The transcript is kept across restarts and its output cannot be recovered,
 * so one stray tap on Clear asks first.
 */
@Composable
internal fun ConsoleClearDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.console_clear_confirm_title)) },
        text = {
            Text(pluralStringResource(R.plurals.console_clear_confirm_body, count, count))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("console.clear.confirm"),
            ) {
                Text(
                    stringResource(R.string.console_clear_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("console.clear.cancel"),
            ) { Text(stringResource(R.string.console_clear_cancel)) }
        },
    )
}
