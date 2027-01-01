package com.github.damontecres.wholphin.ui.redesign

import android.util.LruCache
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.asPainter
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import kotlinx.coroutines.delay

private val LogoCompactHeight = 44.dp

/** How long at most the logo being looked at gives way to the cards */
private const val CARDS_WAIT_MS = 300L

/**
 * The logo, or the title when there is no logo. One is never swapped for the other while looking:
 * a logo already loaded is drawn at once, else its place stays empty until it arrives. If it fails,
 * or is late by [RedesignTokens.LOGO_TIMEOUT_MS], the title is shown and stays as long as the focus
 * does
 */
@Composable
fun StoryTitle(
    title: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
    logoUrl: String? = null,
    above: (@Composable () -> Unit)? = null,
    aboveLimit: Dp = 0.dp,
) {
    if (logoUrl == null) {
        TitleOnly(title, compact, modifier, above, aboveLimit)
        return
    }
    key(title, logoUrl) {
        val context = LocalContext.current
        val density = LocalDensity.current
        val page = LocalPageScroll.current
        // Once drawn it stays with the title, whatever the cache drops
        val drawn = remember { arrayOfNulls<Logo.Ready>(1) }
        val logo = (Logos[logoUrl] as? Logo.Ready)?.also { drawn[0] = it } ?: drawn[0] ?: Logos[logoUrl]
        var gaveUp by remember { mutableStateOf(logo == Logo.Failed) }
        LaunchedEffect(Unit) {
            // Not for a title only passed by: cancelling would not stop the request
            if (Logos[logoUrl] == null) {
                page?.rest() ?: delay(RedesignTokens.STORY_WAIT_MS)
                ImageQueue.afterCards(CARDS_WAIT_MS)
            }
            Logos.load(context, logoUrl, logoSize(density))
        }
        if (logo == Logo.Failed) {
            SideEffect { gaveUp = true }
        }
        if (logo == null && !gaveUp) {
            LaunchedEffect(Unit) {
                delay(RedesignTokens.LOGO_TIMEOUT_MS)
                gaveUp = true
            }
        }
        val height = if (compact) LogoCompactHeight else LogoHeight
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier = modifier.heightIn(min = height),
        ) {
            if (gaveUp || logo == Logo.Failed) {
                TitleOnly(title, compact, above = above, aboveLimit = aboveLimit)
            } else if (logo is Logo.Ready) {
                // A wide logo leaves the top of its room empty
                Above(above, aboveLimit, emptyTop = { it.height - it.width * logo.image.height / logo.image.width.coerceAtLeast(1) }) {
                    Image(
                        painter = remember(logo) { logo.image.asPainter(context) },
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomStart,
                        modifier =
                            Modifier
                                .height(height)
                                .widthIn(max = LogoMaxWidth)
                                .testTag("story_logo"),
                    )
                }
            }
        }
    }
}

private val AboveGap = 10.dp

/**
 * [above] over [content] without taking room: nothing moves for it. It is left out when it would
 * reach higher than [limit] from the top of the screen
 */
@Composable
private fun Above(
    above: (@Composable () -> Unit)?,
    limit: Dp,
    emptyTop: (IntSize) -> Int = { 0 },
    content: @Composable () -> Unit,
) {
    if (above == null) {
        content()
        return
    }
    Layout(contents = listOf(content, above)) { (contents, aboves), constraints ->
        val main = contents.first().measure(constraints)
        val over = aboves.first().measure(Constraints(maxWidth = Constraints.Infinity))
        layout(main.width, main.height) {
            main.place(0, 0)
            val empty = emptyTop(IntSize(main.width, main.height)).coerceAtLeast(0)
            val y = empty - over.height - AboveGap.roundToPx()
            val top = coordinates?.positionInRoot()?.y ?: return@layout
            if (top + y >= limit.roundToPx()) over.placeRelative(0, y)
        }
    }
}

private const val PLOT_ALPHA = .88f
private val PlotPadding = 4.dp

/** Of that many lines of text */
@Composable
private fun textHeight(lines: Int): Dp = with(LocalDensity.current) { AppText.BodyLine.toDp() } * lines

/** The title in large letters */
@Composable
private fun TitleOnly(
    title: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
    above: (@Composable () -> Unit)? = null,
    aboveLimit: Dp = 0.dp,
) {
    if (compact) {
        TitleText(title, RedesignTokens.TitleCompactSize, 1, modifier.widthIn(max = TitleMaxWidth))
    } else {
        // Smaller before being cut: the first step at which the whole title fits in two lines
        val measurer = rememberTextMeasurer()
        val style = LocalTextStyle.current
        BoxWithConstraints(modifier.widthIn(max = TitleMaxWidth)) {
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val density = LocalDensity.current
            val size =
                remember(title, width, height, style, density, measurer) {
                    val key = TitleKey(title, width, height, density.density, density.fontScale, style)
                    titleSizes[key] ?: (
                        RedesignTokens.TitleSteps.firstOrNull { step ->
                            !measurer
                                .measure(
                                    text = title,
                                    style = style.merge(AppText.title(step)),
                                    maxLines = 2,
                                    constraints = Constraints(maxWidth = width, maxHeight = height),
                                ).hasVisualOverflow
                        } ?: RedesignTokens.TitleSteps.last()
                    ).also { titleSizes.put(key, it) }
                }
            Above(above, aboveLimit) { TitleText(title, size, 2) }
        }
    }
}

private val TitleMaxWidth = 620.dp

private data class TitleKey(
    val title: String,
    val width: Int,
    val height: Int,
    val density: Float,
    val fontScale: Float,
    val style: TextStyle,
)

/** A title is measured once, not every time it comes back */
private val titleSizes = LruCache<TitleKey, TextUnit>(64)

@Composable
internal fun TitleText(
    title: String,
    size: TextUnit,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        color = PlayerTheme.Content,
        style = LocalTextStyle.current.merge(AppText.title(size)),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("story_title"),
    )
}

/**
 * The plot. With [onClick] it can be focused, to open the full text & information
 */
@Composable
fun StoryPlot(
    text: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    lines: Int = if (compact) RedesignTokens.PLOT_LINES_COMPACT else RedesignTokens.PLOT_LINES,
) {
    val content: @Composable () -> Unit = {
        Text(
            text = text,
            fontSize = AppText.Body,
            lineHeight = AppText.BodyLine,
            // Above the rows always as high, so the title is at the same height for a short plot too
            minLines = if (compact) lines else 1,
            maxLines = lines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = PlotPadding),
        )
    }
    // The text stays aligned with the title, the focus surface extends around it
    val placed = modifier.offset(x = (-8).dp).width(RedesignTokens.PlotWidth + 16.dp).testTag("story_plot")
    Surface(
        onClick = onClick ?: {},
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.ImageShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content.copy(alpha = PLOT_ALPHA),
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = placed.focusProperties { canFocus = onClick != null },
    ) {
        content()
    }
}

/** A technical datum, [icon] is a FontAwesome string when the text alone does not say what it is */
data class Badge(
    val text: String,
    @param:StringRes val icon: Int? = null,
)

/** A technical datum, as discreet text */
@Composable
fun TechBadge(badge: Badge) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        badge.icon?.let {
            Text(text = stringResource(it), fontFamily = FontAwesome, color = PlayerTheme.ContentMuted, fontSize = 11.sp)
        }
        Text(text = badge.text, color = PlayerTheme.ContentMuted, fontSize = AppText.Note, maxLines = 1)
    }
}

/** How many lines of plot there is room for above the rows */
internal val LocalCompactPlotLines = compositionLocalOf { RedesignTokens.PLOT_LINES_COMPACT }

/**
 * Title, data and plot of the focused content. Missing data is simply not shown
 *
 * @param level what fits, the plot goes first and then the data
 * @param details the line of data, such as [TitleData]
 * @param kicker above the title: what it is part of
 * @param rested false while the focus is only passing by: the room of the data & the plot is kept, so
 * the title does not move, but nothing is composed in it
 */
@Composable
fun Story(
    title: String,
    compact: Boolean,
    level: StoryLevel,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    logoUrl: String? = null,
    plot: String? = null,
    onClickPlot: (() -> Unit)? = null,
    badges: List<Badge> = emptyList(),
    tagline: String? = null,
    credits: String? = null,
    plotModifier: Modifier = Modifier,
    subtitle: String? = null,
    plotLines: Int? = null,
    rested: Boolean = true,
    details: (@Composable () -> Unit)? = null,
    headWidth: Dp = Dp.Unspecified,
    aboveTitle: (@Composable () -> Unit)? = null,
    aboveTitleLimit: Dp = 0.dp,
) {
    // The title & the data are no wider than this
    val head = if (headWidth == Dp.Unspecified) Modifier else Modifier.widthIn(max = headWidth)
    Column(modifier.keptClear()) {
        if (!kicker.isNullOrBlank() && level != StoryLevel.TITLE_ONLY) {
            StoryName(kicker)
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
        }
        // At rest a long title takes what the other lines leave, and is written smaller to fit
        StoryTitle(
            title = title,
            compact = compact,
            logoUrl = logoUrl,
            modifier = head.then(if (compact) Modifier else Modifier.weight(1f, fill = false)),
            above = aboveTitle,
            aboveLimit = aboveTitleLimit,
        )
        if (level == StoryLevel.TITLE_ONLY) return@Column
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            StoryName(subtitle, Modifier.testTag("story_subtitle"))
        }
        if (details != null || (compact && badges.isNotEmpty())) {
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Row(
                modifier = head,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (rested) details?.invoke() else Spacer(Modifier.height(textHeight(1)))
                // Compact there is room for one line only
                if (compact) badges.forEach { TechBadge(it) }
            }
        }
        if (level == StoryLevel.FULL) {
            if (!compact && !tagline.isNullOrBlank()) StoryLine(tagline)
            if (!plot.isNullOrBlank()) {
                val lines = plotLines ?: if (compact) LocalCompactPlotLines.current else RedesignTokens.PLOT_LINES
                Spacer(Modifier.height(4.dp))
                if (rested) {
                    StoryPlot(
                        text = plot,
                        compact = compact,
                        onClick = onClickPlot,
                        lines = lines,
                        modifier = plotModifier,
                    )
                } else {
                    Spacer(Modifier.height(textHeight(lines) + PlotPadding * 2))
                }
            }
        }
        if (!compact) {
            if (!credits.isNullOrBlank()) StoryLine(credits)
            if (badges.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    badges.forEach { TechBadge(it) }
                }
            }
        }
    }
}

/** What stands beside the title: the series, or the episode under its logo */
@Composable
private fun StoryName(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = AppText.Body,
        lineHeight = AppText.BodyLine,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.widthIn(max = TitleMaxWidth),
    )
}

@Composable
private fun StoryLine(text: String) {
    Text(
        text = text,
        color = PlayerTheme.ContentMuted,
        fontSize = AppText.Note,
        lineHeight = AppText.NoteLine,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 6.dp).widthIn(max = TitleMaxWidth),
    )
}
