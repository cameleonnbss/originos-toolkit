package dev.cameleonnbss.originostoolkit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.cameleonnbss.originostoolkit.core.AboutFacts

/**
 * The dedicated About page.
 *
 * It is a real destination with its own header and back arrow, not a pane
 * buried in Settings. The content is the same facts [AboutPane] already
 * carries: the version, the beta channel, the build facts, the release notes,
 * the update check and the first-steps link.
 */
@Composable
fun AboutScreen(
    onOpenUrl: (String) -> Unit,
    onOpenFirstSteps: () -> Unit = {},
    facts: AboutFacts? = null,
    diagnosticReport: (() -> String)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("about.root"),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AboutPane(
            onOpenUrl = onOpenUrl,
            onOpenFirstSteps = onOpenFirstSteps,
            facts = facts,
            diagnosticReport = diagnosticReport,
        )
    }
}
