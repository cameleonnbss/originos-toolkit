package dev.cameleonnbss.originostoolkit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.TweakResult
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.ui.PreviewState
import dev.cameleonnbss.originostoolkit.ui.theme.G2CornerShape
import dev.cameleonnbss.originostoolkit.ui.theme.brandBrush
import dev.cameleonnbss.originostoolkit.ui.theme.glassPanel
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import dev.cameleonnbss.originostoolkit.ui.theme.riskColor
import kotlinx.coroutines.delay

/**
 * A titled card. Every screen is built from these so the app looks coherent.
 *
 * Styled as an OriginOS panel: the rounded shape comes from
 * `MaterialTheme.shapes.medium`, the fill is translucent so the aura shows
 * through, and the edge is a hairline rather than a shadow — OriginOS surfaces
 * are flat and outlined, and a drop shadow reads as stock Material instead.
 */
@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    SectionGroup(
        title = title,
        caption = subtitle,
        modifier = modifier,
        content = { Column(Modifier.padding(16.dp)) { content() } },
    )
}

/**
 * A titled card. The one container every screen is built from.
 *
 * Two things make it read as a system app rather than as stock Material:
 *
 *  * [title] sits **outside** the card, as a quiet uppercase caption. A title
 *    inside the panel competes with the content for the same weight, and when
 *    six panels each do it the page becomes a stack of headlines. OriginOS, iOS
 *    and Material 3's grouped lists all put the label above the plate instead,
 *    which also lets the card start with its first real row.
 *  * the plate is one solid surface with a hairline edge and no elevation. A
 *    translucent fill over the aura makes every panel depend on whatever
 *    happens to be behind it, and a page of semi-transparent panels reads as
 *    washed out rather than layered.
 */
@Composable
fun SectionGroup(
    title: String,
    caption: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        // The panel treatment comes from the active look: a hairline plate in
        // OriginOS, a tonal plate in Expressive, a translucent pane with a bright
        // rim in Glass. One place decides, so every screen follows.
        val look = panelLook()
        Card(
            // Rows appear and disappear inside these panels all the time (a
            // device property that only resolves after a refresh, a details
            // block opening), so the height has to be animated or it snaps.
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(tween(220)),
            shape = look.shape,
            colors = CardDefaults.cardColors(
                // Glass draws its own pane (transmission + refraction + rim), so
                // the card must not paint a flat fill underneath it.
                containerColor = if (look.sheen) Color.Transparent else look.fill,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = if (look.borderWidth > 0.dp) {
                BorderStroke(look.borderWidth, look.border)
            } else {
                null
            },
        ) {
            // Glass gets the real pane treatment: the aura behind the card is
            // resampled through a lens, the rim carries the brand sweep, and a
            // specular band drifts across it. Every other look keeps the flat
            // plate, which is the whole point of having three looks.
            val pane = if (look.sheen) {
                Modifier.fillMaxWidth().glassPanel(look)
            } else {
                Modifier.fillMaxWidth()
            }
            Box(pane) { content() }
        }
        if (caption != null) {
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp),
            )
        }
    }
}

/**
 * One row of a grouped card.
 *
 * Rows are the unit the whole app is made of now: a title, an optional one-line
 * description, something on the right, and a hairline between neighbours. They
 * replace the nested-card-with-two-buttons pattern, which put a card inside a
 * card and then asked the user to tell two near-identical buttons apart.
 */
@Composable
fun GroupRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable (() -> Unit)? = null,
) {
    val clickable = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(modifier.fillMaxWidth().then(clickable)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (description != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (content != null) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { content() }
        }
        if (divider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
        }
    }
}

/**
 * The last row in a group: same metrics, no divider.
 *
 * Kept separate rather than a `last = true` flag because forgetting the flag
 * leaves a hairline floating under the final row, which is the one visual
 * detail that most makes a list look unfinished.
 */
@Composable
fun GroupRowLast(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable (() -> Unit)? = null,
) {
    GroupRow(
        title = title,
        modifier = modifier,
        description = description,
        leading = leading,
        trailing = trailing,
        divider = false,
        onClick = onClick,
        content = content,
    )
}

/** A rounded tinted square that gives a row's text something to sit against. */
@Composable
fun RowIcon(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    background: Color = tint.copy(alpha = 0.12f),
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(background, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun KeyValueRow(label: String, value: String, mono: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Risk + verification + access badges for one tweak.
 *
 * The access badge is computed from the actions rather than trusted from the
 * catalog's `requires` field, so a wrong declaration can never make the app
 * promise something the engine will then refuse.
 */
@Composable
fun TweakBadges(tweak: Tweak) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Badge(tweak.risk.id.uppercase(), riskColor(tweak.risk))
        if (!tweak.verified) Badge(stringResource(R.string.comp_badge_unverified), Color(0xFF8A8F98))
        if (tweak.isOneShot) Badge(stringResource(R.string.comp_badge_one_shot), Color(0xFF8A8F98))
        if (!tweak.reversible) Badge(stringResource(R.string.comp_badge_no_undo), Color(0xFF8A8F98))
        if (Access.runsWithoutShizuku(tweak)) {
            Badge(stringResource(R.string.comp_badge_no_shizuku), Color(0xFF2E9E5B))
        } else {
            Badge(stringResource(R.string.comp_badge_shell), MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * A status chip.
 *
 * A G2 corner needs a larger number than a circular one to read the same, so
 * this is `8.dp` where the circular version was `6.dp` — the chip keeps its
 * shape, it just changes curvature.
 */
@Composable
fun Badge(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), G2CornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/**
 * The search box used by every filterable screen.
 *
 * It exists because four screens each rolled their own and none of them could
 * be cleared: once you had typed something you had to hold backspace until the
 * text was gone. Searching is the main way through a 90-tweak catalog and a
 * 400-package list, so this is worth getting right in one place.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            // AnimatedVisibility keeps the field from twitching as it appears.
            AnimatedVisibility(visible = value.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.comp_clear_search),
                    )
                }
            }
        },
        shape = MaterialTheme.shapes.small,
    )
}

/** Horizontally scrolling row of single-choice pills. */
@Composable
fun PillRow(
    options: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String?) -> Unit,
    allLabel: String = stringResource(R.string.comp_filter_all),
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // A selected filter is filled and the others are quiet outlines. They
        // used to all be outlines with the chosen one simply disabled, which
        // read as "unavailable" rather than "this is the current filter".
        // A blank `allLabel` means the screen has no "any" choice (the theme mode
        // and icon pickers always have one selected), so no empty pill is drawn.
        if (allLabel.isNotBlank()) {
            PillItem(label = allLabel, selected = selected == null) { onSelect(null) }
        }
        options.forEach { (id, label) ->
            PillItem(label = label, selected = selected == id) { onSelect(id) }
        }
    }
}

/** One choice in a [PillRow]. */
@Composable
private fun PillItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    if (selected) {
        Button(
            onClick = onClick,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The thin bar under the header that says the toolkit is working.
 *
 * It slides in and out rather than appearing, because a 3dp line popping the
 * header down by 3dp and back is the kind of jolt that makes an app feel
 * unsteady — and this one is shown for every single command.
 */
@Composable
fun BusyIndicator(busy: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = busy,
        modifier = modifier.fillMaxWidth(),
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
        )
    }
}

/**
 * Fades and lifts its content in when it first appears.
 *
 * Used for lists so a screen assembles instead of snapping into place; [index]
 * staggers the delay, capped so the last row is never noticeably late. Rows
 * keep their own state across recompositions because the effect only runs once.
 */
@Composable
fun AppearIn(index: Int = 0, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(8) * 35).toLong())
        shown = true
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 6 },
    ) { content() }
}

/**
 * The app's own lockup: the ring mark, the wordmark, the tagline, and the
 * brand sweep as an underline.
 *
 * This is the in-app twin of the icon mock-up — the same mark and the same two
 * lines of type — rendered where it can actually be read, since a launcher icon
 * is cropped to a 66dp circle and loses anything written at the bottom.
 */
@Composable
fun BrandLockup(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_logo_ring),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(46.dp),
            )
            Spacer(Modifier.size(14.dp))
            Column {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.size(14.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(brandBrush(), RoundedCornerShape(2.dp)),
        )
    }
}

/**
 * The dashboard hero: the app lockup on an elevated panel.
 *
 * Elevated rather than flat on purpose — this is the one panel on the page that
 * is about the app itself, so it is allowed to sit above the rest.
 */
@Composable
fun HeroCard(modifier: Modifier = Modifier) {
    val look = panelLook(elevated = true)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = look.shape,
        colors = CardDefaults.cardColors(
            containerColor = if (look.sheen) Color.Transparent else look.elevatedFill,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (look.borderWidth > 0.dp) {
            BorderStroke(look.borderWidth, look.border)
        } else {
            null
        },
    ) {
        if (look.sheen) {
            Box(Modifier.fillMaxWidth().glassPanel(look)) {
                BrandLockup(Modifier.padding(18.dp))
            }
        } else {
            BrandLockup(Modifier.padding(18.dp))
        }
    }
}

/** The brand mark on its own, for toolbars and empty states. */
@Composable
fun BrandMark(size: Dp = 30.dp, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(R.drawable.ic_logo_ring),
        contentDescription = null,
        tint = Color.Unspecified,
        modifier = modifier.size(size),
    )
}

@Composable
fun EmptyHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

/** Shows the exact commands a tweak would run, before anything happens. */
@Composable
fun PreviewDialog(preview: PreviewState, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.comp_preview_title, preview.title)) },
        text = {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                preview.commands.forEach { command ->
                    Text(
                        command,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
fun MessageDialog(message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_name)) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.comp_ok)) } },
    )
}

@Composable
fun CommandOutputDialog(output: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.comp_raw_output)) },
        text = {
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Text(
                    output.take(4000),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

/** Generic two-action confirmation used before anything destructive. */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.comp_cancel)) } },
    )
}

/** What just happened: every command, its output, and anything that failed. */
@Composable
fun ResultDialog(result: TweakResult, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (result.reverted) {
                    stringResource(R.string.comp_reverted_title, result.name)
                } else {
                    result.name
                },
            )
        },
        text = {
            Column {
                result.skipped.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                result.steps.forEach { step ->
                    Text(
                        (if (step.ok) "✓ " else "✗ ") + step.command,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = if (step.ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                    if (step.output.isNotBlank() && step.output != "(dry run)") {
                        Text(
                            "    ${step.output.take(400)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
                result.errors.forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}


