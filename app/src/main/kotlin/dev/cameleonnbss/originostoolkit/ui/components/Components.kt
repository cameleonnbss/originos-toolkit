package dev.cameleonnbss.originostoolkit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.TweakResult
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.ui.PreviewState
import dev.cameleonnbss.originostoolkit.ui.theme.G2CornerShape
import dev.cameleonnbss.originostoolkit.ui.theme.LocalHighContrast
import dev.cameleonnbss.originostoolkit.ui.theme.LocalReduceMotion
import dev.cameleonnbss.originostoolkit.ui.theme.LocalThemeStyle
import dev.cameleonnbss.originostoolkit.ui.theme.brandBrush
import dev.cameleonnbss.originostoolkit.ui.theme.glassPanel
import dev.cameleonnbss.originostoolkit.ui.theme.neutralColor
import dev.cameleonnbss.originostoolkit.ui.theme.okColor
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import dev.cameleonnbss.originostoolkit.ui.theme.riskColor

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
            modifier = Modifier
                .padding(start = 8.dp, bottom = 8.dp)
                .semantics { heading() },
        )
        // The panel treatment comes from the active look: a hairline plate in
        // OriginOS, a tonal plate in Expressive, a translucent pane with a bright
        // rim in Glass. One place decides, so every screen follows.
        //
        // No `animateContentSize` here: while that animation runs, the card keeps
        // its old height and the caption or the next card is placed at that old
        // height. The content then grows underneath it, which is exactly the
        // overlap this pass exists to remove. The panel is always measured at the
        // height of its real content.
        PanelCard { content() }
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
 * One plate in the active look, used by every card that is not a plain row.
 *
 * It exists so the two screens that still drew a raw `surface` card (a tweak
 * card and an entry in the curated index) follow the chosen theme instead of
 * looking like OriginOS while the rest of the app is glass or expressive. The
 * content is always laid out in a column: several callers emit more than one
 * row, and rows are never allowed to share coordinates.
 */
@Composable
fun PanelCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    content: @Composable () -> Unit,
) {
    val look = panelLook(elevated)
    // The pane is drawn *outside* the Card's own clip. A rim painted inside the
    // Card would lose its outer half and read as a faint outline; here the lit
    // edge and its shadow sit on the silhouette, the way a bevelled pane does.
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (look.sheen) Modifier.glassPanel(look) else Modifier),
        shape = look.shape,
        colors = CardDefaults.cardColors(
            containerColor = when {
                look.sheen -> Color.Transparent
                elevated -> look.elevatedFill
                else -> look.fill
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = look.elevation),
        border = if (look.borderWidth > 0.dp) {
            BorderStroke(look.borderWidth, look.border)
        } else {
            null
        },
    ) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

/**
 * A click that answers the finger.
 *
 * A ripple is enough feedback for a mouse, but a phone has no hover: a 2% press
 * scale is what makes a large touch target feel attached to the tap. The spring
 * is stiff and quick so a fast scroll does not leave a trail of shrinking rows.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.985f else 1f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.55f, stiffness = 900f)
        },
        label = "press-scale",
    )
    val click = if (onLongClick != null) {
        Modifier.combinedClickable(
            enabled = enabled,
            role = Role.Button,
            onLongClickLabel = onLongClickLabel,
            onLongClick = onLongClick,
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = onClick,
        )
    } else {
        Modifier.clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = interaction,
            indication = LocalIndication.current,
            onClick = onClick,
        )
    }
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(click)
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
    val fontScale = LocalDensity.current.fontScale
    val narrowScreen = LocalConfiguration.current.screenWidthDp < 360
    // This is the root fix for the stacked-text reports. A Row measures its
    // unweighted trailing child first; a long button, badge or value at 1.3x font
    // can take the whole width and leave the weighted title column at 0 dp. The
    // title and the description then have no line box to grow, and the row's
    // neighbours draw over them. On a narrow screen, or as soon as the font is
    // enlarged, the trailing control moves under the text instead. The text gets
    // the full width and every row is measured at its real height.
    val stackTrailing = trailing != null && (fontScale >= 1.15f || narrowScreen)
    val titleStyle = MaterialTheme.typography.bodyLarge.copy(
        lineBreak = LineBreak.Paragraph,
        hyphens = Hyphens.Auto,
    )
    val descriptionStyle = MaterialTheme.typography.bodySmall.copy(
        lineBreak = LineBreak.Paragraph,
        hyphens = Hyphens.Auto,
    )
    val clickable = if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier
    Column(modifier.fillMaxWidth().then(clickable)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            // Top, not centre: a two-line title and a taller trailing control
            // read as one row instead of floating against each other.
            verticalAlignment = Alignment.Top,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = titleStyle)
                if (description != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        description,
                        style = descriptionStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null && !stackTrailing) {
                Spacer(Modifier.width(12.dp))
                // Even in one-line mode the control cannot take more than a
                // third of the row. The old unbounded trailing is what made a
                // long value squeeze the label to nothing.
                Box(
                    modifier = Modifier.widthIn(max = 132.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) { trailing() }
            }
        }
        if (trailing != null && stackTrailing) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (leading != null) 68.dp else 16.dp,
                        end = 16.dp,
                        bottom = 12.dp,
                    ),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) { trailing() }
        }
        if (content != null) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { content() }
        }
        if (divider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                color = if (LocalHighContrast.current) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                },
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
    val shape = when (LocalThemeStyle.current) {
        ThemeStyle.ORIGIN -> G2CornerShape(12.dp)
        ThemeStyle.EXPRESSIVE -> CircleShape
        ThemeStyle.GLASS -> RoundedCornerShape(50)
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(background, shape),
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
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
/**
 * The badges wrap instead of running off the card.
 *
 * A high-risk, unverified, one-shot tweak can carry four badges; in French at
 * 320dp that row used to end underneath the card's own edge. A [FlowRow] gives
 * every badge its width and starts a second line when the first is full.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TweakBadges(tweak: Tweak, runnable: Boolean = true) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Badge(tweak.risk.id.uppercase(), riskColor(tweak.risk))
        if (!tweak.verified) Badge(stringResource(R.string.comp_badge_unverified), neutralColor())
        if (tweak.isOneShot) Badge(stringResource(R.string.comp_badge_one_shot), neutralColor())
        if (!tweak.reversible) Badge(stringResource(R.string.comp_badge_no_undo), neutralColor())
        if (Access.runsWithoutShizuku(tweak)) {
            Badge(stringResource(R.string.comp_badge_no_shizuku), okColor())
        } else {
            Badge(
                stringResource(R.string.comp_badge_needs_shizuku),
                MaterialTheme.colorScheme.primary,
            )
        }
        // The static badge says what the tweak needs; this one says whether it
        // can run on this phone right now. Both are needed: a card that only
        // says "requires Shizuku" does not tell you Shizuku is off.
        if (!runnable) {
            Badge(stringResource(R.string.comp_badge_unavailable), MaterialTheme.colorScheme.error)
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
    // OriginOS cuts a small G2 chip; the two rounded looks use a capsule, which
    // is what makes the same badge read as part of each design language.
    val shape = when (LocalThemeStyle.current) {
        ThemeStyle.ORIGIN -> G2CornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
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
    focusRequester: FocusRequester? = null,
) {
    // High contrast replaces the pane with a real outline: a transparent
    // glass field with no border is the opposite of what the mode promises.
    val glass = LocalThemeStyle.current == ThemeStyle.GLASS && !LocalHighContrast.current
    val reduceMotion = LocalReduceMotion.current
    val shape = if (glass) CircleShape else MaterialTheme.shapes.small
    // A single-line field cannot show the full hint at 200 %. The short hint
    // is not an ellipsis: it is a different, complete label, and TalkBack still
    // receives the full description below.
    val narrowScreen = LocalConfiguration.current.screenWidthDp < 360
    val hint = if (LocalDensity.current.fontScale >= 1.3f || narrowScreen) {
        stringResource(R.string.comp_search_short)
    } else {
        placeholder
    }
    val glassLook = if (glass) panelLook(elevated = true).copy(shape = shape) else null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .then(if (glassLook != null) Modifier.glassPanel(glassLook) else Modifier)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .testTag("search.field")
            .semantics { contentDescription = placeholder },
        singleLine = true,
        placeholder = { Text(hint) },
        leadingIcon = {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = if (glass) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        },
        trailingIcon = {
            // AnimatedVisibility keeps the field from twitching as it appears.
            val clear = @Composable {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.comp_clear_search),
                    )
                }
            }
            if (reduceMotion) {
                if (value.isNotEmpty()) clear()
            } else {
                AnimatedVisibility(visible = value.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    clear()
                }
            }
        },
        shape = shape,
        colors = if (glass) {
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = MaterialTheme.colorScheme.primary,
            )
        } else {
            OutlinedTextFieldDefaults.colors()
        },
    )
}

/**
 * A sentence-long button that wraps instead of clipping.
 *
 * Material's TextButton centres a label that is wider than the button, so at
 * 2x font "How to grant settings access" lost its first and last letters on a
 * 320 dp screen. This keeps the same button role and touch target but gives the
 * label the full row, left aligned, where it can wrap.
 */
@Composable
fun InlineLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text,
            style = style,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Expands a long list in place, one page at a time.
 *
 * The label says how many rows this tap adds. Long lists compose one page at
 * a time, so a phone with hundreds of packages opens quickly and every row
 * keeps its own line instead of turning into one very tall card.
 */
@Composable
fun ShowMoreButton(step: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(onClick = onClick, modifier = modifier) {
            Text(stringResource(R.string.comp_show_more, step))
        }
    }
}

/** A wrapping row of single-choice pills. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillRow(
    options: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String?) -> Unit,
    allLabel: String = stringResource(R.string.comp_filter_all),
    enabled: Boolean = true,
) {
    // A scrolling row clipped its last pill at 2x font: "144" was only half on
    // screen, which reads as a broken control even though it can be scrolled.
    // Wrapping always shows every choice, and at normal size the pills still fit
    // on one line, so the look does not change.
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // A selected filter is filled and the others are quiet outlines. They
        // used to all be outlines with the chosen one simply disabled, which
        // read as "unavailable" rather than "this is the current filter".
        // A blank `allLabel` means the screen has no "any" choice (the theme mode
        // and icon pickers always have one selected), so no empty pill is drawn.
        if (allLabel.isNotBlank()) {
            PillItem(
                label = allLabel,
                tag = "all",
                selected = selected == null,
                enabled = enabled,
            ) { onSelect(null) }
        }
        options.forEach { (id, label) ->
            PillItem(
                label = label,
                tag = id,
                selected = selected == id,
                enabled = enabled,
            ) { onSelect(id) }
        }
    }
}

/** One choice in a [PillRow]. */
@Composable
private fun PillItem(
    label: String,
    tag: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val expressive = LocalThemeStyle.current == ThemeStyle.EXPRESSIVE
    val shape = if (expressive) CircleShape else MaterialTheme.shapes.small
    val selectedState = Modifier
        .testTag("filter.$tag")
        .semantics { this.selected = selected }
    if (expressive) {
        // Material 3 Expressive treats a choice as a tonal block, not an
        // outlined stock button: the selected pill carries the secondary
        // container and a check, the rest sit on the high surface.
        val container = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val content = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = selectedState,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content,
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (selected) 2.dp else 0.dp,
                pressedElevation = 0.dp,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    } else if (selected) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = selectedState,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = selectedState,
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
    val reduceMotion = LocalReduceMotion.current
    val bar = @Composable {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .testTag("busy.bar"),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
        )
    }
    if (reduceMotion) {
        if (busy) bar()
    } else {
        AnimatedVisibility(
            visible = busy,
            modifier = modifier.fillMaxWidth(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            bar()
        }
    }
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
    val stacked = LocalDensity.current.fontScale >= 1.3f
    val brandText: @Composable (Modifier) -> Unit = { textModifier ->
        Column(textModifier) {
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
    Column(modifier.fillMaxWidth()) {
        if (stacked) {
            // The icon and the text become one vertical lockup. Side by side at
            // 1.3x, the 46dp mark + 14dp gap leaves too little for the name.
            Icon(
                painter = painterResource(R.drawable.ic_logo_ring),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(46.dp),
            )
            Spacer(Modifier.height(10.dp))
            brandText(Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_logo_ring),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.size(14.dp))
                brandText(Modifier.weight(1f))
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
    PanelCard(modifier = modifier, elevated = true) {
        BrandLockup(Modifier.padding(18.dp))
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

/**
 * A real empty state, not a blank page: what happened, why, and the next tap.
 *
 * The action is the point. A list that filters down to nothing can always be
 * recovered by clearing the search or the filter, so the screen must offer
 * exactly that instead of making the user find the field again.
 */
@Composable
fun EmptyResultState(
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    tag: String = "empty-state",
) {
    PanelCard(modifier = modifier.testTag(tag)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BrandMark(size = 38.dp)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            if (secondaryLabel != null && onSecondary != null) {
                // Two long French labels do not fit side by side at 2× on a
                // 320 dp phone. Stack them; each keeps the full row.
                OutlinedButton(
                    onClick = onSecondary,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(secondaryLabel) }
                Button(
                    onClick = onPrimary,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(primaryLabel) }
            } else {
                Button(onClick = onPrimary) { Text(primaryLabel) }
            }
        }
    }
}

/** Shows the exact commands a tweak would run, before anything happens. */
@Composable
fun PreviewDialog(preview: PreviewState, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.comp_preview_title, preview.title)) },
        text = {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState()),
            ) {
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
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
fun CommandOutputDialog(output: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.comp_raw_output)) },
        text = {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState()),
            ) {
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

/**
 * The bottom bar itself. Separate from the host so a Paparazzi render can show
 * the exact Material 3 widget the app uses, action button included.
 */
@Composable
fun QuickUndoBar(
    message: String,
    actionLabel: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        modifier = modifier,
        action = if (actionLabel != null) {
            {
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        } else {
            null
        },
        dismissAction = null,
    ) {
        Text(message)
    }
}

/**
 * Springs one transient message in the app's snackbar, then acknowledges it.
 *
 * An optional action turns the bar into a real undo: when the user taps it,
 * [onAction] runs after the bar closes. The action is captured before [onShown]
 * clears the state, so the callback still owns the exact history row.
 */
@Composable
fun MessageSnackbarEffect(
    message: String?,
    hostState: SnackbarHostState,
    onShown: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        onShown()
        val result = hostState.showSnackbar(
            message = text,
            actionLabel = actionLabel,
            withDismissAction = actionLabel == null && text.length > 60,
        )
        if (result == SnackbarResult.ActionPerformed) onAction?.invoke()
    }
}

/** What just happened: every command, its output, and anything that failed. */
@Composable
fun ResultDialog(
    result: TweakResult,
    onDismiss: () -> Unit,
    /** Present only when this exact change is reversible and still in the journal. */
    onRevert: (() -> Unit)? = null,
) {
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
            Column(Modifier.verticalScroll(rememberScrollState())) {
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
                if (result.rebootRequired) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.reboot_result_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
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
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onRevert != null) {
                    TextButton(onClick = onRevert) { Text(stringResource(R.string.action_revert)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
            }
        },
    )
}


