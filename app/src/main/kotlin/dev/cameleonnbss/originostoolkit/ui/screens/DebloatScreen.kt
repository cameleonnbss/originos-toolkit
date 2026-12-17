package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppOrder
import dev.cameleonnbss.originostoolkit.core.SearchText
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.components.ShowMoreButton
import dev.cameleonnbss.originostoolkit.ui.components.TweakBadges
import dev.cameleonnbss.originostoolkit.ui.theme.neutralColor
import dev.cameleonnbss.originostoolkit.ui.theme.stateColor

/** Rows added by one tap of "Show more"; a phone has several hundred packages. */
private const val PACKAGE_PAGE_SIZE = 80

/**
 * Disable OEM and Google packages, reversibly.
 *
 * Uses `pm disable-user --user 0` — never `pm uninstall`. The APK stays on the
 * read-only partition, the data stays put, and re-enabling restores everything.
 * That is the whole reason a no-root debloat cannot brick a phone.
 *
 * All user-facing text goes through `stringResource`; the package names
 * themselves are data and stay as the system reports them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebloatScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenHelp: () -> Unit,
    initialMode: String = "catalog",
) {
    var mode by rememberSaveable { mutableStateOf(initialMode) }
    var query by rememberSaveable { mutableStateOf("") }
    // Keyed on the filter and query: a new search starts from the first page
    // instead of remembering how far the previous list was expanded.
    var visibleCount by rememberSaveable(mode, query) { mutableStateOf(PACKAGE_PAGE_SIZE) }

    LaunchedEffect(Unit) {
        // The list itself comes from PackageManager, so it reads fine without
        // Shizuku. Only the disable/enable taps need the shell user, and those
        // are disabled until it is there.
        if (!state.packagesLoaded) viewModel.loadPackages()
    }

    val catalogTargets = remember(state.catalog) {
        state.catalog.byCategory("debloat")
            .flatMap { tweak ->
                tweak.actions.filter { it.op == "pm_disable" }.mapNotNull { it.packageName }
            }
            .distinct()
    }

    // Sorted by the app name the user sees, not by reverse-DNS package id, and
    // computed once per list or query change instead of on every recomposition.
    val packages = remember(
        mode,
        query,
        state.installed,
        state.disabled,
        state.packageLabels,
        catalogTargets,
    ) {
        val needle = SearchText.normalize(query)
        val base = when (mode) {
            "catalog" -> catalogTargets
            "disabled" -> state.disabled.toList()
            else -> state.installed.toList()
        }.filter { packageName ->
            // Search the app's name as well as its id: nobody knows what
            // "com.vivo.gamewatch" is called, but they can spot "Game Assistant".
            // Accents are ignored on both sides, as in the tweak search.
            needle.isEmpty() ||
                SearchText.normalize(packageName).contains(needle) ||
                state.packageLabels[packageName]?.let { SearchText.normalize(it).contains(needle) } == true
        }
        if (mode == "catalog") base else AppOrder.byLabel(base, state.packageLabels)
    }

    val shown = packages.take(visibleCount)
    val remaining = packages.size - shown.size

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
            title = stringResource(R.string.debloat_section_packages),
            caption = stringResource(R.string.debloat_packages_caption),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (!state.packagesLoaded) {
                        stringResource(R.string.debloat_loading)
                    } else {
                        stringResource(
                            R.string.debloat_counts,
                            state.installed.size,
                            state.disabled.size,
                            stringResource(
                                if (state.packagesViaShell) {
                                    R.string.debloat_via_shell
                                } else {
                                    R.string.debloat_via_app
                                },
                            ),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.packagesLoaded && !state.shizuku.ready) {
                    Spacer(Modifier.height(6.dp))
                    Badge(
                        stringResource(R.string.comp_badge_needs_shizuku),
                        MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.debloat_read_only_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    InlineLink(
                        text = stringResource(R.string.access_help_shizuku),
                        onClick = onOpenHelp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                // Two long French labels do not fit one 320dp row side by side;
                // wrapping keeps both buttons whole instead of clipping the last.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = { viewModel.loadPackages() }) {
                        Text(stringResource(R.string.debloat_refresh_lists))
                    }
                    OutlinedButton(
                        onClick = { viewModel.previewIds(listOf("debloat-vivo-store-browser")) },
                    ) { Text(stringResource(R.string.debloat_preview_bundle)) }
                }
            }
        }

        PillRow(
            options = listOf(
                "catalog" to stringResource(R.string.debloat_filter_catalog, catalogTargets.size),
                "installed" to stringResource(R.string.debloat_filter_installed),
                "disabled" to stringResource(R.string.debloat_filter_disabled, state.disabled.size),
            ),
            selected = mode,
            onSelect = { mode = it ?: "catalog" },
            allLabel = stringResource(R.string.debloat_filter_catalog_plain),
        )

        SearchField(query, { query = it }, stringResource(R.string.debloat_search))

        // Bundled debloat tweaks, one row each: safer than picking packages by hand.
        if (mode == "catalog") {
            val tweaks = state.catalog.byCategory("debloat")
            SectionGroup(
                title = stringResource(R.string.debloat_bundles_title),
                caption = stringResource(R.string.debloat_bundles_caption),
            ) {
                tweaks.forEachIndexed { index, tweak ->
                    val applied = state.isApplied(tweak.id)
                    val runnable = state.canRun(tweak)
                    GroupRow(
                        title = tweak.name,
                        description = tweak.summary,
                        divider = index != tweaks.lastIndex,
                        trailing = {
                            if (applied) {
                                FilledTonalButton(
                                    onClick = { viewModel.revertTweak(tweak.id) },
                                    enabled = runnable,
                                ) {
                                    Text(stringResource(R.string.debloat_restore))
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { viewModel.applyTweak(tweak) },
                                    enabled = runnable,
                                ) {
                                    Text(stringResource(R.string.action_disable))
                                }
                            }
                        },
                        content = {
                            TweakBadges(tweak, runnable)
                            if (!runnable) {
                                InlineLink(
                                    text = stringResource(R.string.access_help_shizuku),
                                    onClick = onOpenHelp,
                                )
                            }
                        },
                    )
                }
                if (tweaks.isEmpty()) {
                    Column(Modifier.padding(16.dp)) {
                        EmptyHint(stringResource(R.string.debloat_empty_bundles))
                    }
                }
            }
        }

        SectionGroup(
            title = when (mode) {
                "disabled" -> stringResource(R.string.debloat_section_disabled)
                "installed" -> stringResource(R.string.debloat_section_installed)
                else -> stringResource(R.string.debloat_section_catalog)
            },
            // Every package is reachable now: the list shows one page at a
            // time and says how many of the total are on screen.
            caption = if (remaining > 0) {
                stringResource(R.string.debloat_showing_count, shown.size, packages.size)
            } else {
                stringResource(R.string.debloat_count_packages, packages.size)
            },
        ) {
            if (shown.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(
                        stringResource(
                            if (!state.packagesLoaded) {
                                R.string.debloat_no_data
                            } else {
                                R.string.debloat_nothing
                            },
                        ),
                    )
                }
            }
            shown.forEachIndexed { index, packageName ->
                val label = state.packageLabels[packageName]
                val installed = state.installed.isEmpty() || packageName in state.installed
                val disabled = packageName in state.disabled
                GroupRow(
                    title = label?.takeIf { it.isNotBlank() && it != packageName } ?: packageName,
                    // The name first: a list of reverse-DNS ids is a list of nothing.
                    description = packageName,
                    modifier = Modifier.testTag("debloat.pkg.$packageName"),
                    divider = index != shown.lastIndex || remaining > 0,
                    trailing = {
                        Badge(
                            text = stringResource(
                                when {
                                    !installed -> R.string.debloat_state_absent
                                    disabled -> R.string.debloat_state_disabled
                                    else -> R.string.debloat_state_enabled
                                },
                            ),
                            color = if (disabled) neutralColor() else stateColor(true),
                        )
                    },
                    // A package toggle is `pm disable-user`, which needs the
                    // shell user. `canWrite` also covers the settings grant, so
                    // it was the wrong test: with that grant the rows looked
                    // tappable and every tap failed.
                    onClick = if (state.shizuku.ready && installed) {
                        { viewModel.setPackageEnabled(packageName, disabled) }
                    } else {
                        null
                    },
                )
            }
            if (remaining > 0) {
                val step = minOf(PACKAGE_PAGE_SIZE, remaining)
                ShowMoreButton(
                    step = step,
                    onClick = { visibleCount += step },
                    modifier = Modifier.testTag("debloat.show_more"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

