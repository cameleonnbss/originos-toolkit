package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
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
@Composable
fun ConsoleScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenUrl: (String) -> Unit,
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
            title = "Shell",
            caption = if (state.shizuku.ready) {
                "Commands run as the shell user (uid 2000), exactly like adb shell."
            } else {
                "No shell user: commands run as this app. Reads work, most writes are refused. " +
                    "Start Shizuku for full access."
            },
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = command,
                        onValueChange = { command = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("settings get system peak_refresh_rate") },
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
                                    contentDescription = "Run",
                                )
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                    )
                    Button(
                        onClick = {
                            viewModel.runConsoleCommand(command)
                            command = ""
                        },
                        enabled = command.isNotBlank() && !state.busy,
                    ) { Text("Run") }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Common commands",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_COMMANDS.forEach { quick ->
                        TextButton(onClick = { viewModel.runConsoleCommand(quick) }) {
                            Text(
                                quick,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }

        SectionGroup(
            title = "Transcript",
            caption = "Kept in memory only, and dropped when the app is closed.",
        ) {
            if (state.console.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint("Nothing run yet. Type a command above, or tap one of the presets.")
                }
            } else {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    state.console.forEachIndexed { index, entry ->
                        ConsoleBlock(entry, index != state.console.lastIndex)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.clearConsole() }) { Text("Clear") }
                        Badge(
                            if (state.shizuku.ready) "SHELL USER" else "APP UID",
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
            title = "Developer options",
            caption = "Android keeps these behind seven taps on the build number; these rows " +
                "open the real screens instead.",
        ) {
            GroupRow(
                title = "Developer options",
                description = "Animation scales, USB debugging, the GPU and display overrides.",
                leading = { RowIcon(Icons.Filled.DeveloperMode) },
                onClick = { openSystem(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) },
            )
            GroupRow(
                title = "Wireless debugging",
                description = "Pair over Wi-Fi — this is the screen inside developer options " +
                    "where Shizuku's wireless route starts too.",
                leading = { RowIcon(Icons.Filled.Wifi) },
                onClick = { openSystem(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) },
            )
            GroupRowLast(
                title = "Shizuku",
                description = "Opens Shizuku itself, to start it or grant this app access.",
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
            title = "Where to look next",
            caption = "The console can only run what the current access level allows.",
        ) {
            GroupRowLast(
                title = "SurfaceFlinger layers",
                description = "Run `dumpsys SurfaceFlinger --list` above, then the frame-timings " +
                    "tool on Home reads the latency of the layer in front.",
                leading = { RowIcon(Icons.Filled.Search) },
                trailing = {
                    Text(
                        "docs",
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
private val QUICK_COMMANDS = listOf(
    "getprop ro.vivo.os.version",
    "settings get system peak_refresh_rate",
    "settings get global window_animation_scale",
    "wm size",
    "wm density",
    "pm list packages -3",
    "dumpsys SurfaceFlinger --list",
)
