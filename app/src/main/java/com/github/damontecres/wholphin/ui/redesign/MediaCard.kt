package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

private val LabelsHeight = 40.dp

/** Height of a [MediaRow], to be given to [LiftRow] */
fun mediaRowHeight(
    cardHeight: Dp,
    showLabels: Boolean,
    fontScale: Float = 1f,
): Dp =
    RedesignTokens.RowTitleHeight + cardHeight + RedesignTokens.CardInset * 2 +
        (if (showLabels) LabelsHeight * fontScale else 0.dp)

/**
 * A card: white fill when focused. The size is the image's, so the user's card settings apply as they are.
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
    image: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(PlayerTheme.ImageShape.topStart)
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = ClickableSurfaceDefaults.shape(shape),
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
        modifier = modifier.width(width + RedesignTokens.CardInset * 2),
    ) {
        Column(Modifier.padding(RedesignTokens.CardInset)) {
            Box(Modifier.size(width, height).clip(shape), content = image)
            if (showLabels) {
                Column(Modifier.height(LabelsHeight * LocalDensity.current.fontScale).padding(horizontal = 4.dp, vertical = 2.dp)) {
                    Text(
                        text = title.orEmpty(),
                        fontSize = PlayerTheme.BodySize,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle.orEmpty(),
                        fontSize = PlayerTheme.CaptionSize,
                        color = LocalContentColor.current.copy(alpha = .7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * A titled horizontal row of cards. Entering it goes to the first card, then back to the last focused one
 *
 * @param spacing the space between images, the user's setting
 */
@Composable
fun <T> MediaRow(
    title: String,
    items: List<T>,
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    card: @Composable (index: Int, item: T, modifier: Modifier) -> Unit,
) {
    val first = remember { FocusRequester() }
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
                    .padding(horizontal = PlayerTheme.ScreenPadding),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy((spacing - RedesignTokens.CardInset * 2).coerceAtLeast(0.dp)),
            contentPadding = PaddingValues(horizontal = PlayerTheme.ScreenPadding - RedesignTokens.CardInset),
            modifier = Modifier.focusRestorer(first),
        ) {
            itemsIndexed(items) { index, item ->
                card(index, item, if (index == 0) Modifier.focusRequester(first) else Modifier)
            }
        }
    }
}
