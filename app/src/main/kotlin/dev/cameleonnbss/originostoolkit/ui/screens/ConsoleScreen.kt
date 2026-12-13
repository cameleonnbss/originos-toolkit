package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.ui.ConsoleEntry
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.GroupRowLast
import dev.cameleonnbss.originostoolkit.ui.components.RowIcon
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup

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
    var command by remember { mutableStateOf("") }
    val context = LocalContext.current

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
                    TextButton(
                        onClick = onOpenHelp,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) {
                        Text(
                            stringResource(R.string.access_help_shizuku),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                // The field takes its own line and the button sits below it. A
                // side-by-side Row at 1.5x font left the field about one glyph
                // wide, which is where its placeholder and the button met.
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            stringResource(R.string.console_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            viewModel.runConsoleCommand(command)
                            command = ""
                        },
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                viewModel.runConsoleCommand(command)
                                command = ""
                            },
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
                        onClick = {
                            viewModel.runConsoleCommand(command)
                            command = ""
                        },
                        enabled = command.isNotBlank() && !state.busy,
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
                    QUICK_COMMANDS.forEach { quick ->
                        TextButton(onClick = { viewModel.runConsoleCommand(quick) }) {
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
        ) {
            if (state.console.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(stringResource(R.string.console_empty))
                }
            } else {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    state.console.forEachIndexed { index, entry ->
                        ConsoleBlock(entry, index != state.console.lastIndex)
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TextButton(onClick = { viewModel.clearConsole() }) {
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
                                .getLaunchIntentForPackage("moe.shizuku.manager")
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
}

@Composable
private fun ConsoleBlock(entry: ConsoleEntry, divider: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
                entry.command,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
            )
        }
        if (entry.output.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(10.dp),
            ) {
                Text(
                    entry.output.take(4000),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (divider) {
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }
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
