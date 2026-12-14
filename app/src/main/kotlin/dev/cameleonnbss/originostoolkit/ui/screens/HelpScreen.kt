package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.TweakSearch
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.CapabilityCard
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.PanelCard
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.SectionCard
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.help.RevertKind
import dev.cameleonnbss.originostoolkit.ui.help.TweakHelp
import dev.cameleonnbss.originostoolkit.ui.help.TweakHelpSection
import dev.cameleonnbss.originostoolkit.ui.theme.LocalReduceMotion
import dev.cameleonnbss.originostoolkit.ui.theme.riskColor

/**
 * The complete help page.
 *
 * The top half is the access guide (Shizuku, the settings grant, root). Below it
 * every catalog tweak has its own reference entry: what it changes, its risk,
 * and the exact way back. The per-tweak entries are built from the same catalog
 * the engine runs, so a new tweak cannot ship without a help section.
 *
 * [focusTweakId] is set when a tweak card sends the user here. The list scrolls
 * to that entry and marks it, so the link lands on the right section instead of
 * the top of a long page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenUrl: (String) -> Unit,
    onBack: () -> Unit,
    focusTweakId: String? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val sections = remember(state.catalog) { TweakHelp.sections(state.catalog) }
    val visible = remember(sections, query) {
        if (query.isBlank()) {
            sections
        } else {
            sections.filter { TweakSearch.matches(it.tweak, query) }
        }
    }
    val listState = rememberLazyListState()
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(focusTweakId, sections, reduceMotion) {
        if (focusTweakId == null) return@LaunchedEffect
        val index = TweakHelp.indexOf(sections, focusTweakId)
        if (index >= 0) {
            // The first two items are the access guide and the search header.
            if (reduceMotion) {
                listState.scrollToItem(FIRST_TWEAK_ITEM + index)
            } else {
                listState.animateScrollToItem(FIRST_TWEAK_ITEM + index)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("help.list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "help-guide") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                    Text(
                        stringResource(R.string.help_works_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                SectionCard(title = stringResource(R.string.help_enable_title)) {
                    // Separate steps by a small gap. At 2x they ran together into
                    // one paragraph, which read as a wall of text rather than a
                    // sequence.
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
                    Text(
                        stringResource(R.string.help_settings_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!state.writeSettingsGranted) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { viewModel.requestWriteSettings() }) {
                            Text(stringResource(R.string.prefs_action_grant))
                        }
                    }
                }

                SectionCard(title = stringResource(R.string.help_needs_title)) {
                    Text(
                        stringResource(R.string.help_needs_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                SectionCard(title = stringResource(R.string.help_root_title)) {
                    Text(
                        stringResource(R.string.help_root_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Text(
                    stringResource(R.string.help_network_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "help-search") {
            SectionGroup(
                title = stringResource(R.string.help_tweaks_title),
                caption = stringResource(R.string.help_tweaks_caption),
            ) {
                Column(Modifier.padding(16.dp)) {
                    SearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(R.string.help_search_hint),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.help_count, sections.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(
            items = visible,
            key = { section -> "help-" + section.tweak.id },
        ) { section ->
            TweakHelpEntry(
                section = section,
                focused = section.tweak.id == focusTweakId,
            )
        }

        if (visible.isEmpty()) {
            item(key = "help-empty") {
                EmptyHint(
                    if (sections.isEmpty()) {
                        stringResource(R.string.help_empty)
                    } else {
                        stringResource(R.string.help_no_match, query, sections.size)
                    },
                )
            }
        }

        item(key = "help-end") { Spacer(Modifier.height(8.dp)) }
    }
}

/**
 * One reference entry.
 *
 * The three questions are answered in the order someone asks them when a tweak
 * misbehaves: what did it change, how risky was it, and how do I put it back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TweakHelpEntry(section: TweakHelpSection, focused: Boolean) {
    val tweak = section.tweak
    val riskLabel = stringResource(
        when (tweak.risk) {
            Risk.LOW -> R.string.help_risk_low
            Risk.MEDIUM -> R.string.help_risk_medium
            Risk.HIGH -> R.string.help_risk_high
        },
    )
    val riskNote = stringResource(
        when (tweak.risk) {
            Risk.LOW -> R.string.help_risk_low_note
            Risk.MEDIUM -> R.string.help_risk_medium_note
            Risk.HIGH -> R.string.help_risk_high_note
        },
    )
    val warning = DangerCopy.warningRes(tweak.id)?.let { stringResource(it) }
        ?: tweak.danger?.warning
    val recovery = DangerCopy.recoveryRes(tweak.id)?.let { stringResource(it) }
        ?: tweak.danger?.recovery

    Column(
        Modifier
            .fillMaxWidth()
            .testTag("help.tweak." + tweak.id),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                tweak.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .testTag("help.title." + tweak.id)
                    .semantics { heading() },
            )
            if (focused) {
                Badge(
                    stringResource(R.string.help_focus_badge),
                    MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Badge(riskLabel, riskColor(tweak.risk))
        Spacer(Modifier.height(8.dp))

        PanelCard {
            Column(Modifier.padding(16.dp)) {
                HelpLabel(
                    stringResource(R.string.help_what),
                    Modifier.testTag("help.what." + tweak.id),
                )
                Text(
                    tweak.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineBreak = LineBreak.Paragraph,
                        hyphens = Hyphens.Auto,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    tweak.details,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineBreak = LineBreak.Paragraph,
                        hyphens = Hyphens.Auto,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(14.dp))
                HelpLabel(
                    stringResource(R.string.help_risk),
                    Modifier.testTag("help.risk." + tweak.id),
                )
                Text(riskNote, style = MaterialTheme.typography.bodyMedium)
                if (warning != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(14.dp))
                HelpLabel(
                    stringResource(R.string.help_how_back),
                    Modifier.testTag("help.return." + tweak.id),
                )
                if (recovery != null) {
                    Text(recovery, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                }
                when (section.kind) {
                    // The localized recovery already names the undo route for
                    // guarded tweaks; repeating the generic sentence under it
                    // reads as two different instructions.
                    RevertKind.DERIVED -> if (recovery == null) {
                        Text(
                            stringResource(R.string.help_return_derived),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    RevertKind.EXPLICIT -> RevertCommandList(section.revertCommands)

                    RevertKind.NO_UNDO -> {
                        Text(
                            stringResource(R.string.help_return_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // A declared one-shot can still name its off command
                        // (fixed performance mode does). Show it when present:
                        // "no journal undo" is not "no way to turn it off".
                        if (section.revertCommands.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            RevertCommandList(section.revertCommands)
                        }
                    }
                }

                if (tweak.requiresReboot) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.help_requires_reboot),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/** The catalog's explicit restore commands, in monospace and selectable. */
@Composable
private fun RevertCommandList(commands: List<String>) {
    Text(
        stringResource(R.string.help_revert_commands),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    SelectionContainer {
        Column {
            commands.forEach { command ->
                Text(
                    command,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

/** A small section label inside an entry, so the three answers stay distinct. */
@Composable
private fun HelpLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 4.dp),
    )
}

/** The first tweak entry follows the access guide and the search header. */
private const val FIRST_TWEAK_ITEM = 2
