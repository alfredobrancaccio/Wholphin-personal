package com.github.damontecres.wholphin.ui.redesign

import android.util.LruCache
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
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
) {
    if (logoUrl == null) {
        TitleOnly(title, compact, modifier)
        return
    }
    key(title, logoUrl) {
        val context = LocalContext.current
        val density = LocalDensity.current
        // Once drawn it stays with the title, whatever the cache drops
        val drawn = remember { arrayOfNulls<Logo.Ready>(1) }
        val logo = (Logos[logoUrl] as? Logo.Ready)?.also { drawn[0] = it } ?: drawn[0] ?: Logos[logoUrl]
        var gaveUp by remember { mutableStateOf(logo == Logo.Failed) }
        LaunchedEffect(Unit) {
            // Not for a title only passed by: cancelling would not stop the request
            if (Logos[logoUrl] == null) delay(RedesignTokens.STORY_WAIT_MS)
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
            contentAlignment = if (compact) Alignment.TopStart else Alignment.BottomStart,
            modifier = modifier.heightIn(min = height),
        ) {
            if (gaveUp || logo == Logo.Failed) {
                TitleOnly(title, compact)
            } else if (logo is Logo.Ready) {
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

/** The title in large letters */
@Composable
private fun TitleOnly(
    title: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    if (compact) {
        TitleText(title, RedesignTokens.TitleCompactSize, 1, modifier.widthIn(max = TitleMaxWidth))
    } else {
        // Smaller before being cut: the first step at which the whole title fits in two lines
        val measurer = rememberTextMeasurer()
        val style = LocalTextStyle.current
        BoxWithConstraints(modifier.widthIn(max = TitleMaxWidth)) {
            val width = constraints.maxWidth
            val density = LocalDensity.current
            val size =
                remember(title, width, style, density, measurer) {
                    val key = TitleKey(title, width, density.density, density.fontScale, style)
                    titleSizes[key] ?: (
                        RedesignTokens.TitleSteps.firstOrNull { step ->
                            !measurer
                                .measure(
                                    text = title,
                                    style = style.merge(titleStyle(step)),
                                    maxLines = 2,
                                    constraints = Constraints(maxWidth = width),
                                ).hasVisualOverflow
                        } ?: RedesignTokens.TitleSteps.last()
                    ).also { titleSizes.put(key, it) }
                }
            TitleText(title, size, 2)
        }
    }
}

private val TitleMaxWidth = 700.dp

private data class TitleKey(
    val title: String,
    val width: Int,
    val density: Float,
    val fontScale: Float,
    val style: TextStyle,
)

/** A title is measured once, not every time it comes back */
private val titleSizes = LruCache<TitleKey, TextUnit>(64)

private fun titleStyle(size: TextUnit) = TextStyle(fontSize = size, lineHeight = size * 1.1f, fontWeight = FontWeight.Bold)

@Composable
private fun TitleText(
    title: String,
    size: TextUnit,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        color = PlayerTheme.Content,
        style = LocalTextStyle.current.merge(titleStyle(size)),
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
            fontSize = PlayerTheme.BodySize,
            lineHeight = 20.sp,
            maxLines = lines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                contentColor = PlayerTheme.Content,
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

/** An outlined technical badge, like the player's */
@Composable
fun TechBadge(badge: Badge) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .border(1.dp, PlayerTheme.ContentMuted.copy(alpha = .4f), RoundedCornerShape(5.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        badge.icon?.let {
            Text(text = stringResource(it), fontFamily = FontAwesome, color = PlayerTheme.ContentMuted, fontSize = 10.sp)
        }
        Text(text = badge.text, color = PlayerTheme.ContentMuted, fontSize = 11.sp, maxLines = 1)
    }
}

/**
 * Title, plot and data of the focused content. Missing data is simply not shown
 *
 * @param level what fits, the plot goes first and then the data
 * @param details the line of data, such as [com.github.damontecres.wholphin.ui.components.QuickDetails]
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
    details: (@Composable () -> Unit)? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        modifier = modifier,
    ) {
        // While compact its line is kept even if empty, the title must not move
        // The title of the page stays above a chapter or a person also when there is less room
        if ((kicker != null && level != StoryLevel.TITLE_ONLY) || (compact && level == StoryLevel.FULL)) {
            Text(
                text = kicker.orEmpty(),
                color = PlayerTheme.Content,
                fontSize = PlayerTheme.BodySize,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = TitleMaxWidth),
            )
        }
        StoryTitle(title = title, compact = compact, logoUrl = logoUrl)
        if (subtitle != null && level != StoryLevel.TITLE_ONLY) {
            Text(
                text = subtitle,
                color = PlayerTheme.Content,
                fontSize = PlayerTheme.BodySize,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = TitleMaxWidth).testTag("story_subtitle"),
            )
        }
        if (level == StoryLevel.FULL) {
            if (!compact && !tagline.isNullOrBlank()) {
                StoryLine(tagline, fontStyle = FontStyle.Italic)
            }
            if (!plot.isNullOrBlank()) {
                StoryPlot(
                    text = plot,
                    compact = compact,
                    onClick = onClickPlot,
                    lines = plotLines ?: if (compact) RedesignTokens.PLOT_LINES_COMPACT else RedesignTokens.PLOT_LINES,
                    // At rest the plot takes what the other lines leave
                    modifier = if (compact) plotModifier else plotModifier.weight(1f, fill = false),
                )
            }
        }
        if (level != StoryLevel.TITLE_ONLY) {
            // Compact there is room for one line only
            if (compact) {
                if (details != null || badges.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        details?.invoke()
                        badges.forEach { TechBadge(it) }
                    }
                }
            } else {
                details?.invoke()
                if (!credits.isNullOrBlank()) StoryLine(credits)
                if (badges.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        badges.forEach { TechBadge(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryLine(
    text: String,
    fontStyle: FontStyle = FontStyle.Normal,
) {
    Text(
        text = text,
        color = PlayerTheme.ContentMuted,
        fontSize = PlayerTheme.CaptionSize,
        fontStyle = fontStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = TitleMaxWidth),
    )
}
