package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the cards of the library grids. Focus is the outline of the other new
 * pages, the image & its marks are the app's ones
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.scale
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.setup.rememberIdColor
import com.github.damontecres.wholphin.ui.util.spoilerFree
import java.util.UUID

/**
 * A title in a grid. An item not loaded yet is a neutral card of the same size
 *
 * @param fillWidth the width of the image to request, in pixels
 */
@Composable
internal fun LibraryCard(
    item: BaseItem?,
    width: Dp,
    height: Dp,
    fillWidth: Int,
    viewOptions: ViewOptions,
    showTitle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The top of the page tells the focused title: nothing is written under the posters */
    coverOnly: Boolean = false,
) {
    // Wholphin-Personal: "No spoilers", only what is shown
    @Suppress("NAME_SHADOWING")
    val item = item?.let { spoilerFree(it) }
    val data = item?.data
    MediaCard(
        width = width,
        height = height,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        title = item?.title,
        subtitle = item?.subtitle,
        showLabels = showTitle && !coverOnly,
        description = if (coverOnly && item != null) listOfNotNull(item.title, item.subtitle).joinToString(", ") else null,
    ) {
        ItemCardImage(
            item = item,
            imageType = viewOptions.imageType.imageType,
            name = item?.name,
            showOverlay = true,
            favorite = data?.userData?.isFavorite ?: false,
            watched = data?.userData?.played ?: false,
            unwatchedCount = data?.userData?.unplayedItemCount ?: -1,
            watchedPercent = data?.userData?.playedPercentage,
            numberOfVersions = data?.mediaSourceCount ?: 0,
            // Without a line under it, a missing poster has the name inside its frame
            useFallbackText = coverOnly,
            contentScale = viewOptions.contentScale.scale,
            fillWidth = fillWidth,
            modifier = Modifier.fillMaxSize().background(LocalPageColors.current.emptyImage, PlayerTheme.ImageShape),
        )
    }
}

/**
 * A genre or a studio: its picture tinted with its color and its name, as in the app. A studio's
 * picture already holds the name, which is only shown when there is none
 */
@Composable
internal fun CategoryCard(
    id: UUID?,
    name: String?,
    imageUrl: String?,
    nameOverImage: Boolean,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var failed by remember(imageUrl) { mutableStateOf(false) }
    val color = rememberIdColor(id)
    MediaCard(
        width = width,
        height = height,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        showLabels = false,
    ) {
        val image = imageUrl != null && !failed
        if (image) {
            CoverImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().alpha(.75f),
            )
        }
        if (nameOverImage || !image) {
            Box(Modifier.fillMaxSize().background(color.copy(alpha = if (nameOverImage) .6f else .4f), PlayerTheme.ImageShape))
            Text(
                text = name.orEmpty(),
                color = PlayerTheme.Content,
                fontSize = AppText.Heading,
                lineHeight = AppText.Heading * 1.2f,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
            )
        }
    }
}
