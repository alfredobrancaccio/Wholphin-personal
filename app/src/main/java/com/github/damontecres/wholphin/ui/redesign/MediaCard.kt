package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.cards.rememberFocusedAfterDelay
import com.github.damontecres.wholphin.ui.enableMarquee
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

private val LabelsHeight = 40.dp

// Of the row's width: about three posters ahead, two of the wider cards
private const val AHEAD_FRACTION = .45f
private const val BEHIND_FRACTION = .3f

/** The side margin of story, commands and rows: smaller where the app's menu is already at the side */
val LocalStartMargin = compositionLocalOf { PlayerTheme.ScreenPadding }

/** Height of a [MediaRow], to be given to [LiftRow] */
fun mediaRowHeight(
    cardHeight: Dp,
    showLabels: Boolean,
    fontScale: Float = 1f,
): Dp =
    RedesignTokens.RowTitleHeight + cardHeight + RedesignTokens.FocusOutline * 2 +
        (if (showLabels) LabelsHeight * fontScale else 0.dp)

/**
 * A card: an outline around the image when focused, the labels under it never change. With [base],
 * for people, the focus is a white base which holds the labels too. The size is the image's, so the user's card settings apply as they are.
 *
 * It does not decide what OK does, [onClick] does: the shape of a card is a user setting
 */
@Composable
fun MediaCard(
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    showLabels: Boolean = true,
    base: Boolean = false,
    image: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // Read while drawing and by the labels only: the card is not composed again when they change
    val focused = interactionSource.collectIsFocusedAsState()
    val scrolling = rememberFocusedAfterDelay(interactionSource)
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(RectangleShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = Color.Transparent,
                focusedContentColor = if (base) PlayerTheme.FocusContent else PlayerTheme.Content,
                pressedContainerColor = Color.Transparent,
                pressedContentColor = if (base) PlayerTheme.FocusContent else PlayerTheme.Content,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        // Around the surface, which clips what is inside it
        modifier =
            modifier
                .width(width)
                .then(if (base) Modifier.focusBase(focused) else Modifier.focusOutline(focused, height)),
    ) {
        Column {
            Box(Modifier.size(width, height).clip(RoundedCornerShape(RedesignTokens.ImageRadius)), content = image)
            if (showLabels) {
                Column(
                    Modifier
                        .height(LabelsHeight * LocalDensity.current.fontScale)
                        .padding(start = 2.dp, end = 2.dp, top = RedesignTokens.FocusOutline + 2.dp),
                ) {
                    CardLabel(title.orEmpty(), scrolling, PlayerTheme.BodySize, FontWeight.SemiBold)
                    CardLabel(
                        subtitle.orEmpty(),
                        scrolling,
                        PlayerTheme.CaptionSize,
                        color = LocalContentColor.current.copy(alpha = .7f),
                    )
                }
            }
        }
    }
}

/**
 * One line under a card, ending with dots if it does not fit. Once the focus has been there for a
 * while it scrolls instead, as in the app's cards
 */
@Composable
private fun CardLabel(
    text: String,
    scrollingState: State<Boolean>,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified,
) {
    val scrolling = scrollingState.value
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = if (scrolling) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().then(if (scrolling) Modifier.enableMarquee(true) else Modifier),
    )
}

/**
 * A titled horizontal row of cards, moved under the focus as [RowScroll] says. Entering it goes to the first card, then back to the last focused one
 *
 * @param key what identifies an item, repeated values are told apart
 * @param spacing the space between images, the user's setting
 * @param logos the logo of each item, loaded ahead for the story. [posters] are waited for first
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> MediaRow(
    title: String,
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    logos: List<String?>? = null,
    posters: List<String?> = emptyList(),
    card: @Composable (index: Int, item: T, modifier: Modifier) -> Unit,
) {
    val first = remember { FocusRequester() }
    val keys = remember(items) { uniqueKeys(items.map(key)) }
    // Cards past the edges are ready before the focus gets there
    val listState = rememberLazyListState(cacheWindow = remember { LazyLayoutCacheWindow(AHEAD_FRACTION, BEHIND_FRACTION) })
    val scroll = rememberRowScroll(listState)
    if (logos != null && logos.any { it != null }) {
        val context = LocalContext.current
        val size = logoSize(LocalDensity.current)
        LaunchedEffect(logos, posters, size) { Logos.prefetch(context, listState, logos, posters, size) }
    }
    Column(modifier) {
        Text(
            text = title,
            color = PlayerTheme.Content,
            fontSize = PlayerTheme.TitleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .height(RedesignTokens.RowTitleHeight)
                    .padding(horizontal = LocalStartMargin.current),
        )
        FocusRow(
            scroll = scroll,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            // The room for the outline of the focused card
            contentPadding = PaddingValues(horizontal = LocalStartMargin.current, vertical = RedesignTokens.FocusOutline),
            modifier = Modifier.focusRestorer(first),
        ) {
            itemsIndexed(items, key = { index, _ -> keys[index] }, contentType = { _, _ -> "card" }) { index, item ->
                card(index, item, scroll.element(index).then(if (index == 0) Modifier.focusRequester(first) else Modifier))
            }
        }
    }
}

/** The same values as text, the repeated ones numbered: a lazy list cannot have two equal keys */
internal fun uniqueKeys(values: List<Any>): List<String> {
    val seen = mutableMapOf<String, Int>()
    return values.map {
        val text = it.toString()
        val times = seen.merge(text, 1, Int::plus)!!
        if (times == 1) text else "$text#$times"
    }
}
