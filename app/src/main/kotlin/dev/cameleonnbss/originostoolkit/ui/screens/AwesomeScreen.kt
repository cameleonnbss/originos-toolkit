package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AwesomeFilter
import dev.cameleonnbss.originostoolkit.core.model.AwesomeEntry
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
// ToolkitViewModel is kept in the signature so the screen can grow actions later.
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.PanelCard
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.SectionCard
import dev.cameleonnbss.originostoolkit.ui.components.pressable
import dev.cameleonnbss.originostoolkit.ui.theme.accessColor

/**
 * The curated index, shipped inside the app.
 *
 * This is the "awesome OriginOS" list: every entry says up front what it needs
 * (nothing, ADB, Shizuku, or root) so nobody installs a rooted tool by mistake.
 * Tapping an entry opens the upstream repository in a browser.
 */
@Composable
fun AwesomeScreen(
    state: ToolkitUiState,
    viewModel: ToolkitViewModel,
    onOpenUrl: (String) -> Unit,
    initialQuery: String = "",
) {
    // Local to this screen: a browsing filter, not a stored preference. A
    // rotation must not clear the search or switch the no-root filter back.
    var noRootOnly by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val total = remember(state.catalog.awesome) { AwesomeFilter.total(state.catalog.awesome) }
    val sections = remember(state.catalog.awesome, query, noRootOnly) {
        AwesomeFilter.filter(state.catalog.awesome, query, noRootOnly)
    }
    val shown = remember(sections) { sections.sumOf { section -> section.entries.size } }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionCard(
            title = stringResource(R.string.discover_title),
            subtitle = stringResource(R.string.discover_subtitle),
        ) {
            Text(
                stringResource(R.string.discover_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.discover_no_root_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        stringResource(R.string.discover_no_root_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val noRootLabel = stringResource(R.string.discover_no_root_title)
                Switch(
                    checked = noRootOnly,
                    onCheckedChange = { noRootOnly = it },
                    modifier = Modifier.semantics { contentDescription = noRootLabel },
                )
            }
        }

        if (state.catalog.awesome.isEmpty()) {
            EmptyHint(stringResource(R.string.discover_missing))
            return@Column
        }

        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.discover_search_hint),
        )
        Text(
            stringResource(R.string.discover_showing, shown, total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("discover.count"),
        )

        sections.forEach { section ->
            SectionCard(title = section.name, subtitle = section.blurb.ifBlank { null }) {
                section.entries.forEach { entry ->
                    EntryRow(entry, onOpenUrl)
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        if (shown == 0) {
            EmptyHint(
                stringResource(
                    when {
                        query.isNotBlank() -> R.string.discover_no_match
                        noRootOnly -> R.string.discover_no_root_empty
                        else -> R.string.discover_missing
                    },
                ),
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EntryRow(entry: AwesomeEntry, onOpenUrl: (String) -> Unit) {
    // The badge is an unweighted child of the title row, so it is measured
    // first. At 2x font "NO-ROOT" took enough width to leave "Android
    // Platform Tools" at "Android Platfor…". The badge drops below the name on
    // a narrow screen or a large font, the same rule GroupRow uses.
    val stackBadge = LocalDensity.current.fontScale >= 1.15f ||
        LocalConfiguration.current.screenWidthDp < 360
    val badge: @Composable () -> Unit = {
        Badge(entry.access.uppercase(), accessColor(entry.access))
    }
    PanelCard(modifier = Modifier.pressable(onClick = { onOpenUrl(entry.url) })) {
        Column(Modifier.padding(12.dp)) {
            if (stackBadge) {
                Text(
                    entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                badge()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    badge()
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                entry.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            // A repository path has no spaces and can be 67 characters long.
            // Two lines were not enough at 200 % text: the tail was ellipsised
            // on every long entry. Let the path take the lines it needs; the
            // card grows instead of hiding where the link goes.
            Text(
                entry.repo.ifBlank { entry.url.removePrefix("https://github.com/") },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
