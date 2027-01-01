package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.enableMarquee
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow

/** The title & the note under a card */
val CardLabelsHeight = 46.dp

/** The side margin of story, commands and rows: smaller where the app's menu is already at the side */
val LocalStartMargin = compositionLocalOf { PlayerTheme.ScreenPadding }

/** Height of a [MediaRow], to be given to [LiftRow] */
fun mediaRowHeight(
    cardHeight: Dp,
    showLabels: Boolean,
    fontScale: Float = 1f,
): Dp =
    RedesignTokens.RowTitleHeight + cardHeight + RedesignTokens.FocusOutline * 2 +
        (if (showLabels) CardLabelsHeight * fontScale else 0.dp)

/**
 * A card: with the focus it comes forward with a white line around its image, the others of its row
 * step back. The size is the image's, so the user's card settings apply as they are.
 *
 * It does not decide what OK does, [onClick] does: the shape of a card is a user setting
 *
 * @param description what a screen reader says, for a card whose name is not written under it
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
    description: String? = null,
    image: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // Read while drawing and by the labels only: the card is not composed again when they change
    val focused = interactionSource.collectIsFocusedAsState()
    val scrolling = rememberFocusedForLong(focused)
    val progress = rememberFocusProgress(focused)
    val row = LocalFocusRow.current
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = remember { UnseenByTheSurface(interactionSource) },
        shape = ClickableSurfaceDefaults.shape(RectangleShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = Color.Transparent,
                focusedContentColor = PlayerTheme.Content,
                pressedContainerColor = Color.Transparent,
                pressedContentColor = PlayerTheme.Content,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        // Around the surface, which clips what is inside it
        modifier =
            modifier
                .width(width)
                .focusOutline(progress, height)
                .coverShaped(height)
                .inFrontWith(focused)
                .described(description),
    ) {
        Column {
            Box(
                Modifier
                    .size(width, height)
                    .clip(RoundedCornerShape(RedesignTokens.ImageRadius))
                    .dimmedByOthers(row, progress),
                content = image,
            )
            if (showLabels) {
                Column(
                    Modifier
                        .height(CardLabelsHeight * LocalDensity.current.fontScale)
                        .padding(top = 7.dp),
                ) {
                    CardLabel(title.orEmpty(), scrolling, AppText.Body, AppText.Body * 1.25f, FontWeight.Medium)
                    CardLabel(
                        subtitle.orEmpty(),
                        scrolling,
                        AppText.Note,
                        AppText.Note * 1.25f,
                        color = LocalContentColor.current.copy(alpha = .65f),
                    )
                }
            }
        }
    }
}

private fun Modifier.described(description: String?) = if (description == null) this else semantics { contentDescription = description }

/**
 * The name inside the frame of a card which has neither an image nor a line under it. A screen reader
 * has it from the card already, see [MediaCard]
 */
@Composable
internal fun NameInside(
    name: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant).padding(8.dp),
    ) {
        Text(
            text = name.orEmpty(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { hideFromAccessibility() },
        )
    }
}

/**
 * The TV surface composes itself again in every frame while the focus comes & goes, also when it has
 * nothing to show for it, as here. It tells what happens to it, but does not look at it
 */
private class UnseenByTheSurface(
    private val source: MutableInteractionSource,
) : MutableInteractionSource by source {
    override val interactions: Flow<Interaction> = emptyFlow()
}

/** Over the cards beside it, as the surface would do */
private fun Modifier.inFrontWith(focused: State<Boolean>) =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0, zIndex = if (focused.value) .5f else 0f) }
    }

/** As the app's cards know it, but without composing the card again when the focus comes and goes */
@Composable
private fun rememberFocusedForLong(focused: State<Boolean>): State<Boolean> {
    val state = remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        snapshotFlow { focused.value }.collectLatest {
            if (it) delay(500)
            state.value = it
        }
    }
    return state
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
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified,
) {
    val scrolling = scrollingState.value
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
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
 * @param logos the logo of each item, loaded ahead for the story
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
    card: @Composable (index: Int, item: T, modifier: Modifier) -> Unit,
) {
    val first = remember { FocusRequester() }
    val keys = remember(items) { uniqueKeys(items.map(key)) }
    val listState = rememberCardListState()
    val scroll = rememberRowScroll(listState)
    if (logos != null && logos.any { it != null }) {
        val context = LocalContext.current
        val size = logoSize(LocalDensity.current)
        val page = LocalPageScroll.current
        LaunchedEffect(logos, size) {
            page?.rest()
            Logos.prefetch(context, listState, logos, size)
        }
    }
    Column(modifier.readyAgain()) {
        Text(
            text = title,
            color = PlayerTheme.Content,
            fontSize = AppText.Heading,
            lineHeight = AppText.Heading * 1.2f,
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
