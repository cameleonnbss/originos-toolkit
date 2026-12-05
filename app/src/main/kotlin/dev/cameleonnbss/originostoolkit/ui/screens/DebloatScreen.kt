package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.GroupRow
import dev.cameleonnbss.originostoolkit.ui.components.PillRow
import dev.cameleonnbss.originostoolkit.ui.components.SearchField
import dev.cameleonnbss.originostoolkit.ui.components.SectionGroup

/** Rows rendered at once; a phone has several hundred packages. */
private const val PACKAGE_ROW_LIMIT = 200

/**
 * Disable OEM and Google packages, reversibly.
 *
 * Uses `pm disable-user --user 0` — never `pm uninstall`. The APK stays on the
 * read-only partition, the data stays put, and re-enabling restores everything.
 * That is the whole reason a no-root debloat cannot brick a phone.
 */
@Composable
fun DebloatScreen(state: ToolkitUiState, viewModel: ToolkitViewModel) {
    var mode by remember { mutableStateOf("catalog") }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (!state.packagesLoaded) viewModel.loadPackages()
    }

    val catalogTargets = remember(state.catalog) {
        state.catalog.byCategory("debloat")
            .flatMap { tweak ->
                tweak.actions.filter { it.op == "pm_disable" }.mapNotNull { it.packageName }
            }
            .distinct()
    }

    val packages = when (mode) {
        "catalog" -> catalogTargets
        "disabled" -> state.disabled.toList().sorted()
        else -> state.installed.toList().sorted()
    }.filter { packageName ->
        // Search the app's name as well as its id: nobody knows what
        // "com.vivo.gamewatch" is called, but they can spot "Game Assistant".
        query.isBlank() ||
            packageName.contains(query, ignoreCase = true) ||
            state.packageLabels[packageName]?.contains(query, ignoreCase = true) == true
    }

    val shown = packages.take(PACKAGE_ROW_LIMIT)

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SectionGroup(
            title = "Packages",
            caption = "Disabled packages stay installed and keep their data. Re-enable any of " +
                "them at any time, and nothing here is ever uninstalled.",
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (!state.packagesLoaded) {
                        "Reading the package list…"
                    } else {
                        "${state.installed.size} installed · ${state.disabled.size} disabled · " +
                            if (state.packagesViaShell) "read through Shizuku" else "read by this app"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.packagesLoaded && !state.canWrite) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Reading needs no privileges — tapping does. Start Shizuku to enable " +
                            "or disable a package.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.loadPackages() }) { Text("Refresh lists") }
                    OutlinedButton(
                        onClick = { viewModel.previewIds(listOf("debloat-vivo-store-browser")) },
                    ) { Text("Preview a bundle") }
                }
            }
        }

        PillRow(
            options = listOf(
                "catalog" to "Catalog targets (${catalogTargets.size})",
                "installed" to "All installed",
                "disabled" to "Disabled (${state.disabled.size})",
            ),
            selected = mode,
            onSelect = { mode = it ?: "catalog" },
            allLabel = "Catalog targets",
        )

        SearchField(query, { query = it }, "Filter packages by name or id")

        // Bundled debloat tweaks, one row each: safer than picking packages by hand.
        if (mode == "catalog") {
            val tweaks = state.catalog.byCategory("debloat")
            SectionGroup(
                title = "Bundled bundles",
                caption = "Each one disables a named set of packages, and can be restored as a set.",
            ) {
                tweaks.forEachIndexed { index, tweak ->
                    val applied = state.isApplied(tweak.id)
                    GroupRow(
                        title = tweak.name,
                        description = tweak.summary,
                        divider = index != tweaks.lastIndex,
                        trailing = {
                            if (applied) {
                                FilledTonalButton(onClick = { viewModel.revertTweak(tweak.id) }) {
                                    Text("Restore")
                                }
                            } else {
                                FilledTonalButton(onClick = { viewModel.applyTweak(tweak) }) {
                                    Text("Disable")
                                }
                            }
                        },
                    )
                }
                if (tweaks.isEmpty()) {
                    Column(Modifier.padding(16.dp)) {
                        EmptyHint("No debloat bundles in the catalog.")
                    }
                }
            }
        }

        SectionGroup(
            title = when (mode) {
                "disabled" -> "Disabled"
                "installed" -> "Installed"
                else -> "Catalog targets"
            },
            // Said honestly before: the list stops at 200 rows and the header still
            // claimed to be counting all of them, so the tail looked missing rather
            // than capped.
            caption = if (packages.size > PACKAGE_ROW_LIMIT) {
                "Showing the first $PACKAGE_ROW_LIMIT of ${packages.size} package(s). " +
                    "Filter to narrow it down."
            } else {
                "${packages.size} package(s)"
            },
        ) {
            if (shown.isEmpty()) {
                Column(Modifier.padding(16.dp)) {
                    EmptyHint(
                        if (!state.packagesLoaded) {
                            "No package data yet. Start Shizuku, then refresh."
                        } else {
                            "Nothing here. Try another filter."
                        },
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
                    divider = index != shown.lastIndex,
                    trailing = {
                        Badge(
                            text = when {
                                !installed -> "ABSENT"
                                disabled -> "DISABLED"
                                else -> "ENABLED"
                            },
                            color = if (disabled) ColorDisabled else ColorEnabled,
                        )
                    },
                    onClick = if (state.canWrite && installed) {
                        { viewModel.setPackageEnabled(packageName, disabled) }
                    } else {
                        null
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

private val ColorEnabled = Color(0xFF2E9E5B)
private val ColorDisabled = Color(0xFF8A8F98)
