package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: what is written over the image of a card. One sign, always white, and
 * how far it has been watched. Which ones are wanted is still the user's choice
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization

/** Readable on any image */
private val MarkSurface = Veil.copy(alpha = .72f)
private val Track = Color.White.copy(alpha = .25f)

/**
 * The first which applies: watched, how many are left, favorite, how many versions
 *
 * @param text shown when there is no other sign, such as the number of an episode
 */
@Composable
fun BoxScope.CardMarks(
    type: ItemCardImageType,
    favorite: Boolean,
    watched: Boolean,
    unwatchedCount: Int,
    watchedPercent: Double?,
    versions: Int,
    text: String? = null,
) {
    val wanted = LocalInterfaceCustomization.current
    val percent = watchedPercent ?: 0.0
    val partly = percent > 0 && percent < 100
    Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
        when {
            watched && !partly && wanted.watchedIndicator.contains(type) -> {
                IconMark(R.drawable.personal_ic_check, R.string.player_watched, "mark_watched")
            }

            unwatchedCount > 0 && wanted.unwatchedCount -> {
                TextMark(unwatchedCount.toString(), "mark_count")
            }

            favorite && wanted.favoriteIndicator -> {
                IconMark(R.drawable.personal_ic_favorite_filled, R.string.personal_key_favorite, "mark_favorite")
            }

            versions > 1 && wanted.versionsIndicator -> {
                TextMark("×$versions", "mark_versions")
            }

            !text.isNullOrBlank() -> {
                TextMark(text, "mark_text")
            }
        }
    }
    if (partly && wanted.watchProgress.contains(type)) {
        ProgressLine((percent / 100).toFloat(), Modifier.align(Alignment.BottomStart))
    }
}

/** How far it has been watched, along the bottom of the cover: as large as the cover itself */
@Composable
fun ProgressLine(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val cover = PlayerTheme.ImageShape.createOutline(size, layoutDirection, this)

                fun line(
                    part: Float,
                    least: Float,
                ) = progressBar(cover, size, part, RedesignTokens.ProgressHeight.toPx(), least, rtl)
                val track = line(1f, 0f)
                val watched = line(fraction, LeastWatched.toPx())
                onDrawBehind {
                    track?.let { drawPath(it, Track) }
                    watched?.let { drawPath(it, PlayerTheme.Content) }
                }
            }.testTag("card_progress"),
    )
}

/** The least of it which is seen: where the cover is still curving */
private val LeastWatched = 12.dp

@Composable
internal fun IconMark(
    icon: Int,
    description: Int,
    tag: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(22.dp).background(MarkSurface, PlayerTheme.SmallShape).testTag(tag),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(description),
            tint = PlayerTheme.Content,
            modifier = Modifier.fillMaxSize().padding(3.dp),
        )
    }
}

@Composable
private fun TextMark(
    text: String,
    tag: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .sizeIn(minWidth = 22.dp, minHeight = 22.dp)
                .background(MarkSurface, PlayerTheme.SmallShape)
                .padding(horizontal = 6.dp)
                .testTag(tag),
    ) {
        Text(
            text = text,
            color = PlayerTheme.Content,
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
