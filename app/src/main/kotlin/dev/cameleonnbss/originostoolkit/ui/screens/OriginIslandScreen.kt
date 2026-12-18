package dev.cameleonnbss.originostoolkit.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.IslandRecast
import dev.cameleonnbss.originostoolkit.core.OriginIsland
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.service.OriginIslandSender
import dev.cameleonnbss.originostoolkit.ui.components.Badge
import dev.cameleonnbss.originostoolkit.ui.components.EmptyHint
import dev.cameleonnbss.originostoolkit.ui.components.SectionCard
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Island tab, OriginOS-style: two quiet cards. The first decides *what*
 * rides the island — an app picker with per-app templates behind a single
 * switch. The second is the payload playground, reduced to title, content and
 * template row; the verbose protocol prose lives in docs/ORIGINISLAND.md and
 * off the screen.
 */
@Composable
fun OriginIslandScreen() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val scope = rememberCoroutineScope()

    // -- recast state ---------------------------------------------------------
    var recastOn by remember { mutableStateOf(prefs.islandRecastEnabled) }
    var picked by remember { mutableStateOf(prefs.islandApps()) }
    var templateFor by remember { mutableStateOf(prefs.islandAppTemplates()) }
    var templateTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var listenerGranted by remember { mutableStateOf(listenerEnabled(context)) }
    // Tapping "grant" leaves for a system screen and comes back to the same
    // composition, so a value read once never noticed the grant it had just
    // sent the user to make.
    LifecycleResumeEffect(Unit) {
        listenerGranted = listenerEnabled(context)
        onPauseOrDispose { }
    }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }

    // Read once, off the main thread. Blocking the first frame on
    // queryIntentActivities across every launcher app was a visible stall.
    val installedApps = rememberInstalledApps()

    // Decoding an icon is a PackageManager round trip plus a bitmap scale, and
    // this row recomposes on every scroll frame. Caching keeps that off the
    // main thread's critical path after the first paint.
    val icons = remember { HashMap<String, ImageBitmap?>() }
    val iconFor: (String) -> ImageBitmap? = { pkg ->
        if (icons.containsKey(pkg)) icons[pkg] else appIcon(context, pkg).also { icons[pkg] = it }
    }

    // -- playground state -----------------------------------------------------
    // The pre-filled sample is copy, not data: it is what a first-time user
    // reads in the preview, so it follows the interface language.
    val sampleContent = stringResource(R.string.island_default_content)
    // The playground is something the user types into: keep the edits across
    // a rotation or a look change. The content stays null until edited so an
    // untouched preview still follows a language change.
    var title by rememberSaveable { mutableStateOf("OriginOS Toolkit") }
    var editedContent by rememberSaveable { mutableStateOf<String?>(null) }
    val content = editedContent ?: sampleContent
    var templateName by rememberSaveable {
        mutableStateOf(OriginIsland.OriginIslandTemplate.CAPSULE.name)
    }
    val template = OriginIsland.OriginIslandTemplate.entries
        .firstOrNull { candidate -> candidate.name == templateName }
        ?: OriginIsland.OriginIslandTemplate.CAPSULE
    var progress by rememberSaveable { mutableStateOf(60f) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            // This page was the only tab without page padding: its section
            // captions and cards started at x = 8 dp and touched the screen
            // edge, while every other screen sits at 16 dp.
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RecastCard(
            recastOn = recastOn,
            onToggle = { on ->
                recastOn = on
                prefs.islandRecastEnabled = on
            },
            listenerGranted = listenerGranted,
            onGrantListener = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            picked = picked,
            onPick = { pkg ->
                val nowPicked = pkg !in picked
                picked = (if (nowPicked) picked + pkg else picked - pkg).also {
                    prefs.setIslandApps(it)
                }
                // A media app reads best as icon + text, the way OriginOS casts
                // its own media pills; the user can still override per app.
                if (nowPicked) {
                    val app = installedApps.firstOrNull { it.pkg == pkg }
                    if (app != null &&
                        IslandRecast.kindFor(app.label, pkg) != IslandRecast.AppKind.OTHER &&
                        templateFor[pkg] == null
                    ) {
                        templateFor = templateFor + (pkg to OriginIsland.OriginIslandTemplate.TEXT_ICON.id)
                        prefs.setIslandTemplate(pkg, OriginIsland.OriginIslandTemplate.TEXT_ICON.id)
                    }
                }
            },
            onTemplateRequest = { pkg -> templateTarget = pkg },
            filter = filter,
            onFilter = { filter = it },
            installedApps = installedApps,
            iconFor = iconFor,
            labelFor = { pkg -> OriginIslandSender.appLabel(context, pkg) },
        )

        if (templateTarget != null) {
            TemplateSheet(
                current = templateFor[templateTarget] ?: OriginIsland.OriginIslandTemplate.CAPSULE.id,
                onPick = { id ->
                    templateTarget?.let { pkg ->
                        templateFor = templateFor + (pkg to id)
                        prefs.setIslandTemplate(pkg, id)
                    }
                    templateTarget = null
                },
                onDismiss = { templateTarget = null },
            )
        }

        PlaygroundCard(
            title = title,
            onTitle = { title = it },
            content = content,
            onContent = { editedContent = it },
            template = template,
            onTemplate = { templateName = it.name },
            progress = progress,
            onProgress = { progress = it },
            onSend = {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        OriginIslandSender.post(
                            context,
                            OriginIsland.Request(
                                id = OriginIslandSender.ID_ISLAND,
                                title = title.ifBlank { "OriginOS Toolkit" },
                                content = content,
                                template = template,
                                progress = progress.toInt(),
                                progressMax = 100,
                            ),
                        )
                    }
                    android.widget.Toast.makeText(context, result, android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onUnmount = {
                scope.launch { withContext(Dispatchers.IO) { OriginIslandSender.cancel(context) } }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecastCard(
    recastOn: Boolean,
    onToggle: (Boolean) -> Unit,
    listenerGranted: Boolean,
    onGrantListener: () -> Unit,
    picked: List<String>,
    onPick: (String) -> Unit,
    onTemplateRequest: (String) -> Unit,
    filter: String?,
    onFilter: (String?) -> Unit,
    installedApps: List<AppRow>,
    iconFor: (String) -> ImageBitmap?,
    labelFor: (String) -> String,
) {
    SectionCard(title = stringResource(R.string.island_recast_title)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.island_recast_switch),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            val recastLabel = stringResource(R.string.island_recast_switch)
            Switch(
                checked = recastOn,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = recastLabel },
            )
        }
        if (recastOn && !listenerGranted) {
            TextButton(onClick = onGrantListener) {
                Text(stringResource(R.string.island_grant_listener))
            }
        }
        if (recastOn) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    null to stringResource(R.string.island_filter_all),
                    IslandRecast.AppKind.MUSIC.name to stringResource(R.string.island_filter_music),
                    IslandRecast.AppKind.NAVIGATION.name to stringResource(R.string.island_filter_navigation),
                ).forEach { (id, label) ->
                    androidx.compose.material3.FilterChip(
                        selected = filter == id,
                        onClick = { onFilter(if (filter == id) null else id) },
                        label = { Text(label) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            AppPickerChips(
                picked = picked,
                onPick = onPick,
                onTemplateRequest = onTemplateRequest,
                installedApps = installedApps,
                iconFor = iconFor,
                labelFor = labelFor,
                filter = filter,
            )
        }
    }
}

@Composable
internal fun AppPickerChips(
    picked: List<String>,
    onPick: (String) -> Unit,
    onTemplateRequest: (String) -> Unit,
    installedApps: List<AppRow>,
    iconFor: (String) -> ImageBitmap?,
    labelFor: (String) -> String,
    filter: String?,
) {
    // Picked apps first, then everything else; a single horizontal row keeps
    // the card at OriginOS compactness instead of a scrolling settings list.
    // The quick filters (music, navigation) narrow the row instead of hiding
    // the picked set: a filtered-out picked app stays in the row.
    val visible = installedApps.filter { app ->
        filter == null || IslandRecast.kindFor(app.label, app.pkg).name == filter || app.pkg in picked
    }
    val ordered = picked.mapNotNull { pkg -> visible.firstOrNull { it.pkg == pkg } } +
        visible.filter { it.pkg !in picked }
    if (ordered.isEmpty()) {
        EmptyHint(stringResource(R.string.island_picker_empty))
        return
    }

    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ordered.forEach { app ->
            val isPicked = app.pkg in picked
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .selectable(
                        selected = isPicked,
                        role = Role.Checkbox,
                        onClick = { onPick(app.pkg) },
                    )
                    .testTag("island.app.${app.pkg}")
                    .semantics { contentDescription = app.label }
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isPicked) 0.9f else 0.45f),
                        RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                val icon: ImageBitmap? = iconFor(app.pkg)
                if (icon != null) {
                    Image(icon, contentDescription = null, modifier = Modifier.size(34.dp))
                } else {
                    Box(
                        Modifier
                            .size(34.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    app.label,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
                if (isPicked) {
                    Text(
                        stringResource(R.string.island_tap_template),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .testTag("island.template.open.${app.pkg}")
                            .clickable(role = Role.Button) { onTemplateRequest(app.pkg) },
                    )
                } else if (IslandRecast.kindFor(app.label, app.pkg) != IslandRecast.AppKind.OTHER) {
                    Text(
                        stringResource(R.string.island_media_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The per-app template chooser, as a compact dialog. */
@Composable
private fun TemplateSheet(current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.island_template_pick_title)) },
        text = {
            Column {
                OriginIsland.OriginIslandTemplate.entries.forEach { candidate ->
                    TextButton(
                        onClick = { onPick(candidate.id) },
                        modifier = Modifier.testTag("island.template.option.${candidate.key}"),
                    ) {
                        Text(
                            templateLabel(candidate) +
                                if (candidate.id == current) " ✓" else "",
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.island_close)) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaygroundCard(
    title: String,
    onTitle: (String) -> Unit,
    content: String,
    onContent: (String) -> Unit,
    template: OriginIsland.OriginIslandTemplate,
    onTemplate: (OriginIsland.OriginIslandTemplate) -> Unit,
    progress: Float,
    onProgress: (Float) -> Unit,
    onSend: () -> Unit,
    onUnmount: () -> Unit,
) {
    SectionCard(title = stringResource(R.string.island_playground_title)) {
        IslandPreview(template, title, content, progress.toInt())

        Spacer(Modifier.height(10.dp))
        // Label above the field rather than floating inside it: at 200 % the
        // floating label and a single-line value overlapped and the value was
        // ellipsised. A separate wrapping label and a multi-line field stay
        // readable in every language.
        Text(
            stringResource(R.string.island_field_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = title,
            onValueChange = onTitle,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("island.title"),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.island_field_content),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = content,
            onValueChange = onContent,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("island.content"),
        )

        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OriginIsland.OriginIslandTemplate.entries.forEach { candidate ->
                androidx.compose.material3.FilterChip(
                    selected = template == candidate,
                    onClick = { onTemplate(candidate) },
                    modifier = Modifier.testTag("island.template.${candidate.key}"),
                    label = { Text(templateLabel(candidate)) },
                )
            }
        }

        if (template == OriginIsland.OriginIslandTemplate.PROGRESS) {
            Text(
                stringResource(R.string.island_progress_value, progress.toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = progress,
                onValueChange = onProgress,
                valueRange = 0f..100f,
                modifier = Modifier.testTag("island.progress"),
            )
        }

        Spacer(Modifier.height(10.dp))
        // Two labels in one Row clipped the second one on a 320dp screen at a
        // large font. FlowRow keeps both buttons whole and wraps if needed.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.material3.Button(onClick = onSend) {
                Text(stringResource(R.string.island_send))
            }
            TextButton(onClick = onUnmount) {
                Text(stringResource(R.string.island_unmount))
            }
        }
    }
}

@Composable
private fun templateLabel(template: OriginIsland.OriginIslandTemplate): String = when (template) {
    OriginIsland.OriginIslandTemplate.RHYTHM -> stringResource(R.string.island_tpl_rhythm)
    OriginIsland.OriginIslandTemplate.PROGRESS -> stringResource(R.string.island_tpl_progress)
    OriginIsland.OriginIslandTemplate.LOADING -> stringResource(R.string.island_tpl_loading)
    OriginIsland.OriginIslandTemplate.TEXT_ICON -> stringResource(R.string.island_tpl_text_icon)
    OriginIsland.OriginIslandTemplate.ICON_TEXT -> stringResource(R.string.island_tpl_icon_text)
    OriginIsland.OriginIslandTemplate.CAPSULE -> stringResource(R.string.island_tpl_capsule)
}

/** One app in the picker: package plus the label the chip shows. */
internal data class AppRow(val pkg: String, val label: String)

private fun loadApps(context: android.content.Context): List<AppRow> {
    val manager = context.packageManager
    val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER)
    return manager.queryIntentActivities(intent, 0)
        .map { resolved ->
            AppRow(
                pkg = resolved.activityInfo.packageName,
                label = resolved.loadLabel(manager).toString(),
            )
        }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

private fun appIcon(context: android.content.Context, pkg: String): androidx.compose.ui.graphics.ImageBitmap? =
    runCatching {
        context.packageManager.getApplicationIcon(pkg).toBitmap(64, 64).asImageBitmap()
    }.getOrNull()

private fun listenerEnabled(context: android.content.Context): Boolean {
    // The parsing lives in IslandRecast so it can be unit tested without an
    // Android context; this is only the ContentResolver read.
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners",
    )
    return IslandRecast.listenerEnabled(enabled, context.packageName)
}

/** Reads the app list off the main thread; the first frame shows it empty. */
@Composable
private fun rememberInstalledApps(): List<AppRow> {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppRow>>(emptyList()) }
    LaunchedEffect(context) {
        apps = withContext(Dispatchers.IO) { loadApps(context) }
    }
    return apps
}

/**
 * The island preview: a dark pill with a camera-cutout notch, the fixed left
 * side (icon + title), and the right side drawn per template. Shape only —
 * the real renderer is vivo's.
 */
@Composable
private fun IslandPreview(
    template: OriginIsland.OriginIslandTemplate,
    title: String,
    content: String,
    progress: Int,
) {
    Row(
        Modifier
            .fillMaxWidth()
            // Shape only: the real pill is drawn by vivo's renderer, and the
            // shortened lines here are a miniature, not readable content. Keep
            // them out of the 200 % text audit and out of TalkBack.
            .clearAndSetSemantics {}
            .background(Color(0xFF101418), RoundedCornerShape(24.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The camera cutout sits between the two sides, as on the device.
        Box(
            Modifier
                .size(18.dp)
                .background(Color(0xFF05070A), CircleShape),
        )
        Spacer(Modifier.size(10.dp))
        Text(
            title,
            color = Color(0xFFF2F4F7),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.size(10.dp))
        when (template) {
            OriginIsland.OriginIslandTemplate.RHYTHM -> {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(4) { index ->
                        Box(
                            Modifier
                                .size(width = 4.dp, height = (8 + (index % 3) * 4).dp)
                                .background(Color(0xFF80CBC4), RoundedCornerShape(2.dp)),
                        )
                    }
                }
            }

            OriginIsland.OriginIslandTemplate.PROGRESS -> {
                Text(
                    "$progress%",
                    color = Color(0xFF80CBC4),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            OriginIsland.OriginIslandTemplate.LOADING -> {
                Box(
                    Modifier
                        .size(14.dp)
                        .background(Color(0xFF80CBC4), CircleShape),
                )
            }

            OriginIsland.OriginIslandTemplate.TEXT_ICON -> {
                Text(
                    content,
                    color = Color(0xFFF2F4F7),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.size(6.dp))
                Box(Modifier.size(12.dp).background(Color(0xFF80CBC4), CircleShape))
            }

            OriginIsland.OriginIslandTemplate.ICON_TEXT -> {
                Box(Modifier.size(12.dp).background(Color(0xFF80CBC4), CircleShape))
                Spacer(Modifier.size(6.dp))
                Text(
                    content,
                    color = Color(0xFFF2F4F7),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }

            OriginIsland.OriginIslandTemplate.CAPSULE -> {
                Text(
                    content,
                    color = Color(0xFF06231F),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .background(Color(0xFF80CBC4), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
