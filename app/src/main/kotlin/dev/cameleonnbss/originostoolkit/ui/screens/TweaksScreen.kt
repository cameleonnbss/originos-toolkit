package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.SupportState
import dev.cameleonnbss.originostoolkit.core.TweakFilter
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.CompatibilityLine
import dev.cameleonnbss.originostoolkit.ui.components.DangerConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.DangerCopy
import dev.cameleonnbss.originostoolkit.ui.components.UnsupportedConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.EmptyResultState
import dev.cameleonnbss.originostoolkit.ui.components.InlineLink
import dev.cameleonnbss.originostoolkit.ui.components.PanelCard
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.ShizukuEmptyState
import dev.cameleonnbss.originostoolkit.ui.components.TweakBadges
import dev.cameleonnbss.originostoolkit.ui.components.pressable
import dev.cameleonnbss.originostoolkit.ui.theme.LocalReduceMotion
import dev.cameleonnbss.originostoolkit.ui.theme.stateColor
import kotlinx.coroutines.delay

@Composable
fun TweaksScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenHelp: () -> Unit,
    initialCategory: String? = null,
    initialQuery: String = "",
    /** Set by the "Mes favoris" App Shortcut. */
    initialFilter: TweakFilter? = null,
    /** Set by the "Rechercher un tweak" App Shortcut. */
    focusSearch: Boolean = false,
    /** Called once the shortcut filter/focus has been applied, so it is one-shot. */
    onShortcutConsumed: () -> Unit = {},
    // Every card links to its own reference entry. Defaulted so older callers
    // (previews, restored screens) keep compiling; the app always passes it.
    onOpenTweakHelp: (String) -> Unit = {},
) {
    // These three survive a rotation, a theme switch and a language switch.
    // The filter is stored by enum name because Compose can save a String and
    // not an arbitrary enum; an unknown name falls back to "no filter" rather
    // than crashing on a restored state from an older build.
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var filterName by rememberSaveable { mutableStateOf(initialFilter?.name) }
    val searchFocus = remember { FocusRequester() }

    // A shortcut can arrive while the tab is already on screen. The first
    // composition takes the default; this effect handles the warm launch.
    LaunchedEffect(initialFilter, focusSearch) {
        if (initialFilter != null) filterName = initialFilter.name
        if (focusSearch) runCatching { searchFocus.requestFocus() }
        if (initialFilter != null || focusSearch) onShortcutConsumed()
    }

    // Live search has no submit button. Waiting for the typing to settle keeps
    // "ref", "refr", "refre" out of the history and stores the query the user
    // actually read. The store de-duplicates and caps the list at five.
    LaunchedEffect(query) {
        val candidate = query.trim()
        if (candidate.length < 2) return@LaunchedEffect
        delay(900)
        viewModel.recordSearch(candidate)
    }
    val filter = filterName?.let { name ->
        runCatching { TweakFilter.valueOf(name) }.getOrNull()
    }
    // Stored by tweak id and force flag so the confirmation survives a
    // rotation or a look change; the catalog resolves the tweak again.
    var confirmDangerId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDangerForce by rememberSaveable { mutableStateOf(false) }
    var confirmUnsupportedId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmUnsupportedForce by rememberSaveable { mutableStateOf(false) }

    fun applyNow(tweak: Tweak, force: Boolean) {
        viewModel.applyTweak(tweak, force = force)
    }

    // The compatibility warning comes first, then the danger notice: a phone
    // that is not meant to run the tweak must hear that before it hears how to
    // recover from it.
    fun askDanger(tweak: Tweak, force: Boolean) {
        if (DangerCopy.requiresConfirmation(tweak)) {
            confirmDangerId = tweak.id
            confirmDangerForce = force
        } else {
            applyNow(tweak, force)
        }
    }

    fun requestApply(tweak: Tweak, force: Boolean = false) {
        if (state.supportFor(tweak).state == SupportState.UNSUPPORTED) {
            confirmUnsupportedId = tweak.id
            confirmUnsupportedForce = force
        } else {
            askDanger(tweak, force)
        }
    }

    val categories = state.catalog.categories.filter {
        it.id != ToolkitUiState.EXPERIMENTAL_CATEGORY || state.experimentalEnabled
    }
    // This used to run on every recomposition of the page. With a 100+ entry
    // catalog that is wasted work for every journal update; the result only
    // changes when a filter changes or the catalog itself is replaced.
    val tweaks = remember(
        state.catalog,
        category,
        query,
        filter,
        state.experimentalEnabled,
        state.verifiedOnly,
        state.favorites,
        state.journal,
    ) {
        state.filteredTweaks(category, query, filter)
    }

    val selectedBlurb = state.catalog.categories.firstOrNull { it.id == category }?.blurb

    LazyColumn(
        Modifier.fillMaxSize().testTag("tweaks.list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.catalog.tweaks.isEmpty()) {
            item {
                EmptyResultState(
                    title = stringResource(R.string.tweaks_catalog_empty),
                    body = state.catalogError?.let {
                        stringResource(R.string.tweaks_catalog_error, it)
                    } ?: stringResource(R.string.tweaks_catalog_empty_body),
                    primaryLabel = stringResource(R.string.tweaks_catalog_retry),
                    onPrimary = { viewModel.refresh() },
                    tag = "tweaks.catalog-empty",
                )
            }
            return@LazyColumn
        }

        // The list still shows every tweak; this says why the shell ones are
        // disabled and gives the only next step that matters.
        item {
            ShizukuEmptyState(
                state = state,
                onRetry = { viewModel.retryShizuku() },
                onOpenHelp = onOpenHelp,
            )
        }

        // Search first: the field is the fastest way through the catalog, so it
        // sits above the category pills rather than two rows below them.
        item {
            SearchField(
                query,
                { query = it },
                stringResource(R.string.tweaks_search_hint),
                focusRequester = searchFocus,
            )
        }

        if (query.isBlank() && state.recentSearches.isNotEmpty()) {
            item {
                RecentSearches(
                    searches = state.recentSearches,
                    onSelect = { query = it },
                    onClear = { viewModel.clearSearchHistory() },
                )
            }
        }

        item {
            PillRow(
                options = categories.map { it.id to it.name },
                selected = category,
                onSelect = { category = it },
                allLabel = stringResource(R.string.tweaks_all_label, state.catalog.tweaks.size),
            )
        }

        if (selectedBlurb != null) {
            item {
                Text(
                    selectedBlurb,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            PillRow(
                options = listOf(
                    TweakFilter.NO_SHIZUKU.name to stringResource(R.string.tweaks_filter_no_shizuku),
                    TweakFilter.FAVORITES.name to stringResource(R.string.tweaks_filter_favorites),
                    TweakFilter.APPLIED.name to stringResource(R.string.tweaks_filter_applied),
                ),
                selected = filter?.name,
                onSelect = { id -> filterName = id },
                allLabel = stringResource(R.string.tweaks_filter_all),
            )
        }

        item {
            Text(
                stringResource(R.string.tweaks_count, tweaks.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Lazy on purpose: the catalog is around ninety expandable cards, each
        // with animated markers, so composing every one at once made this the
        // heaviest page in the app. Now only the rows on screen are composed and
        // kept; the rest are built when they scroll in.
        items(
            items = tweaks,
            key = { it.id },
            // Every row is the same kind of card. Telling LazyColumn so lets it
            // reuse a composition slot when a row scrolls out and another in.
            contentType = { "tweak" },
        ) { tweak ->
            TweakCard(
                tweak = tweak,
                state = state,
                viewModel = viewModel,
                onOpenHelp = onOpenHelp,
                onOpenTweakHelp = onOpenTweakHelp,
                onRequestApply = ::requestApply,
            )
        }

        if (tweaks.isEmpty()) {
            item {
                val clearAll: () -> Unit = {
                    query = ""
                    category = null
                    filterName = null
                }
                when {
                    query.isNotBlank() -> EmptyResultState(
                        title = stringResource(R.string.tweaks_empty_title_query),
                        body = stringResource(R.string.tweaks_search_empty, query),
                        primaryLabel = stringResource(R.string.tweaks_search_clear),
                        onPrimary = { query = "" },
                        secondaryLabel = if (filter != null) {
                            stringResource(R.string.tweaks_reset_filters)
                        } else {
                            null
                        },
                        onSecondary = if (filter != null) clearAll else null,
                        tag = "tweaks.empty-query",
                    )

                    filter != null -> EmptyResultState(
                        title = stringResource(R.string.tweaks_empty_title_filter),
                        body = stringResource(
                            when (filter) {
                                TweakFilter.NO_SHIZUKU -> R.string.tweaks_filter_empty_no_shizuku
                                TweakFilter.FAVORITES -> R.string.tweaks_filter_empty_favorites
                                TweakFilter.APPLIED -> R.string.tweaks_filter_empty_applied
                            },
                        ),
                        primaryLabel = stringResource(R.string.tweaks_reset_filters),
                        onPrimary = clearAll,
                        tag = "tweaks.empty-filter",
                    )

                    else -> EmptyResultState(
                        title = stringResource(R.string.tweaks_no_match),
                        body = stringResource(R.string.tweaks_no_match_body),
                        primaryLabel = stringResource(R.string.tweaks_show_all),
                        onPrimary = clearAll,
                        tag = "tweaks.empty-category",
                    )
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    confirmUnsupportedId?.let { id ->
        state.catalog.tweak(id)?.let { tweak ->
            UnsupportedConfirmDialog(
                tweak = tweak,
                support = state.supportFor(tweak),
                onConfirm = {
                    confirmUnsupportedId = null
                    askDanger(tweak, confirmUnsupportedForce)
                },
                onDismiss = { confirmUnsupportedId = null },
            )
        }
    }

    confirmDangerId?.let { id ->
        state.catalog.tweak(id)?.let { tweak ->
            DangerConfirmDialog(
                tweak = tweak,
                onConfirm = {
                    confirmDangerId = null
                    applyNow(tweak, confirmDangerForce)
                },
                onDismiss = { confirmDangerId = null },
            )
        }
    }
}

/** The last five searches, shown only while the field is empty. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecentSearches(
    searches: List<String>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.tweaks_recent_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = onClear,
                modifier = Modifier.testTag("search.recent.clear"),
            ) {
                Text(stringResource(R.string.tweaks_recent_clear))
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            searches.take(5).forEachIndexed { index, search ->
                OutlinedButton(
                    onClick = { onSelect(search) },
                    modifier = Modifier.testTag("search.recent.$index"),
                ) {
                    Text(search)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TweakCard(
    tweak: Tweak,
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenHelp: () -> Unit,
    onOpenTweakHelp: (String) -> Unit,
    onRequestApply: (Tweak, Boolean) -> Unit,
) {
    var expanded by rememberSaveable(tweak.id) { mutableStateOf(false) }
    val applied = state.isApplied(tweak.id)
    val favorite = tweak.id in state.favorites
    val hintRes = state.accessHintRes(tweak)
    val runnable = hintRes == null
    var menuOpen by rememberSaveable(tweak.id) { mutableStateOf(false) }
    val menuTitle = stringResource(R.string.tweaks_menu_title, tweak.name)
    val menuLongPress = stringResource(R.string.tweaks_menu_long_press, tweak.name)
    val applyLabel = stringResource(R.string.tweaks_apply_named, tweak.name)
    val revertLabel = stringResource(R.string.tweaks_revert_named, tweak.name)
    val reapplyLabel = stringResource(R.string.tweaks_reapply_named, tweak.name)
    val commandsLabel = stringResource(R.string.tweaks_commands_named, tweak.name)
    val support = state.supportFor(tweak)

    // The marker is the only feedback that an apply landed, and it used to swap
    // instantly. Crossfading plus a small scale pop makes the change register
    // without adding a message for every tap.
    val reduceMotion = LocalReduceMotion.current
    val markerColor by animateColorAsState(
        stateColor(applied),
        if (reduceMotion) snap() else tween(320),
        label = "marker",
    )
    val markerScale by animateFloatAsState(
        if (applied) 1.15f else 1f,
        if (reduceMotion) snap() else tween(320),
        label = "markerScale",
    )
    val chevron by animateFloatAsState(
        if (expanded) 180f else 0f,
        if (reduceMotion) snap() else tween(200),
        label = "chevron",
    )

    // The tweak card is a panel like every other one, so a glass or an
    // expressive build no longer shows a flat OriginOS plate here.
    PanelCard {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            // The header is the whole affordance: tapping anywhere on it opens
            // the row. Ninety rows each carrying three buttons made the list
            // look like a control panel rather than a catalogue.
            Row(
                Modifier
                    .fillMaxWidth()
                    .testTag("tweak.header." + tweak.id)
                    .pressable(
                        onClick = { expanded = !expanded },
                        onLongClick = { menuOpen = true },
                        onLongClickLabel = menuLongPress,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (applied) {
                        Icons.Filled.RadioButtonChecked
                    } else {
                        Icons.Filled.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = markerColor,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer {
                            scaleX = markerScale
                            scaleY = markerScale
                        },
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    // At 2x the title column is ~200 dp wide, narrower than a
                    // long token such as "background-network". Paragraph breaks
                    // plus hyphens keep that token readable instead of cutting
                    // it mid-syllable; the same rule the grouped rows use.
                    Text(
                        tweak.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineBreak = LineBreak.Paragraph,
                            hyphens = Hyphens.Auto,
                        ),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tweak.summary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineBreak = LineBreak.Paragraph,
                            hyphens = Hyphens.Auto,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    CompatibilityLine(
                        support = support,
                        modifier = Modifier.testTag("tweak.support." + tweak.id),
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = { viewModel.toggleFavorite(tweak.id) },
                    modifier = Modifier.testTag("tweak.favorite." + tweak.id),
                ) {
                    Icon(
                        if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = stringResource(
                            if (favorite) R.string.tweaks_favorite_remove_named else R.string.tweaks_favorite_add_named,
                            tweak.name,
                        ),
                        tint = if (favorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) {
                        stringResource(R.string.tweaks_details_hide_named, tweak.name)
                    } else {
                        stringResource(R.string.tweaks_details_show_named, tweak.name)
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .testTag("tweak.details." + tweak.id)
                        .graphicsLayer { rotationZ = chevron },
                )
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier
                    .testTag("tweak.menu." + tweak.id)
                    .semantics { paneTitle = menuTitle },
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (applied) R.string.tweaks_menu_revert else R.string.action_apply,
                            ),
                        )
                    },
                    enabled = runnable,
                    onClick = {
                        menuOpen = false
                        if (applied) {
                            viewModel.revertTweak(tweak.id)
                        } else {
                            onRequestApply(tweak, false)
                        }
                    },
                    modifier = Modifier.testTag("tweak.menu.action." + tweak.id),
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (favorite) R.string.tweaks_favorite_remove else R.string.tweaks_favorite_add,
                            ),
                        )
                    },
                    onClick = {
                        menuOpen = false
                        viewModel.toggleFavorite(tweak.id)
                    },
                    modifier = Modifier.testTag("tweak.menu.favorite." + tweak.id),
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tweaks_menu_detail)) },
                    onClick = {
                        menuOpen = false
                        expanded = true
                    },
                    modifier = Modifier.testTag("tweak.menu.detail." + tweak.id),
                )
            }

            Spacer(Modifier.height(8.dp))
            TweakBadges(tweak, runnable)

            // The reference entry is one tap away from the card it describes.
            // It stays visible when the card is collapsed: "what does this do,
            // and how do I undo it" is exactly the question asked before the
            // details are opened.
            InlineLink(
                text = stringResource(R.string.tweaks_help_link),
                onClick = { onOpenTweakHelp(tweak.id) },
                modifier = Modifier.testTag("tweak.help." + tweak.id),
            )

            // A disabled card must say why and offer the next step without
            // making the user expand it first. The old hint lived inside the
            // details, so a row that could not run looked identical to one that
            // could until you opened it.
            if (!tweak.reversible) {
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.tweaks_no_undo_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (applied && tweak.requiresReboot) {
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.reboot_card_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            hintRes?.let { hint ->
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(hint),
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineBreak = LineBreak.Paragraph,
                        hyphens = Hyphens.Auto,
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
                InlineLink(
                    text = stringResource(
                        if (Access.of(tweak) == AccessLevel.SHELL) {
                            R.string.access_help_shizuku
                        } else {
                            R.string.access_help_settings
                        },
                    ),
                    onClick = onOpenHelp,
                )
            }

            // Compose the hidden details only after a tap. An AnimatedVisibility
            // was created for every row even while it was closed; with 100+
            // rows that is one transition machinery per card. The chevron still
            // rotates, and the row opens in one frame instead of 200 ms.
            if (expanded) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Text(tweak.details, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    val anyOs = stringResource(R.string.tweaks_originos_any)
                    Text(
                        stringResource(
                            R.string.tweaks_originos_line,
                            tweak.originOs.joinToString(", ").ifEmpty { anyOs },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (applied) {
                            Button(
                                onClick = { viewModel.revertTweak(tweak.id) },
                                enabled = runnable,
                                modifier = Modifier
                                    .testTag("tweak.revert." + tweak.id)
                                    .semantics { contentDescription = revertLabel },
                            ) {
                                Text(stringResource(R.string.action_revert))
                            }
                            OutlinedButton(
                                onClick = {
                                    onRequestApply(tweak, true)
                                },
                                enabled = runnable,
                                modifier = Modifier
                                    .testTag("tweak.reapply." + tweak.id)
                                    .semantics { contentDescription = reapplyLabel },
                            ) {
                                Text(stringResource(R.string.tweaks_reapply))
                            }
                        } else {
                            Button(
                                onClick = {
                                    onRequestApply(tweak, false)
                                },
                                enabled = runnable,
                                modifier = Modifier
                                    .testTag("tweak.apply." + tweak.id)
                                    .semantics { contentDescription = applyLabel },
                            ) {
                                Text(stringResource(R.string.action_apply))
                            }
                            // Previewing stays enabled: the commands are worth seeing
                            // even when this build cannot run them yet.
                            OutlinedButton(
                                onClick = { viewModel.previewTweak(tweak) },
                                modifier = Modifier
                                    .testTag("tweak.commands." + tweak.id)
                                    .semantics { contentDescription = commandsLabel },
                            ) {
                                Text(stringResource(R.string.tweaks_commands))
                            }
                        }
                    }
                }
            }
        }
    }
}
