package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Wholphin-Personal redesign: the open artist, album & loose song, without their data source. The
 * data & the actions are those of the app's pages, see MusicTitleScreens.kt
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.LongKey
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.MediaRow
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.extensions.ticks
import java.util.UUID

private val HeaderImage = 140.dp
private val CardSize = 114.dp
private val PosterHeight = 150.dp

/** Songs already passed after which Back goes to the first one, as in the app's page */
private const val BACK_TO_FIRST = 3

/** The commands under the header: what is null is not offered */
data class MusicCommands(
    val onPlay: () -> Unit,
    val onShuffle: (() -> Unit)?,
    val onInstantMix: () -> Unit,
    val onFavorite: () -> Unit,
    val onMore: () -> Unit,
)

enum class CardShape { SQUARE, POSTER, OWN }

/** A row of cards */
data class CardRow(
    val key: String,
    val title: String,
    val items: List<BaseItem?>,
    val onClick: (BaseItem) -> Unit,
    /** Null where holding OK does nothing, as in the app */
    val onLongClick: ((Int, BaseItem) -> Unit)?,
    val shape: CardShape = CardShape.SQUARE,
)

/** The songs of a page */
data class SongList(
    val title: String,
    val items: List<BaseItem?>,
    val numbered: Boolean,
    val showArtist: Boolean,
    val onClick: (Int, BaseItem) -> Unit,
    val onLongClick: (Int, BaseItem) -> Unit,
    val onMore: (Int, BaseItem) -> Unit,
)

/**
 * @param meta what is known about the title, on one line
 * @param startSong the song to arrive on, from a song opened elsewhere
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MusicTitleContent(
    title: String,
    meta: List<String>,
    overview: String?,
    imageUrl: String?,
    favorite: Boolean,
    commands: MusicCommands,
    playingId: UUID?,
    queuedIds: Set<UUID>,
    modifier: Modifier = Modifier,
    songs: SongList? = null,
    rows: List<CardRow> = emptyList(),
    extras: List<ExtrasItem> = emptyList(),
    onExtra: (ExtrasItem) -> Unit = {},
    startSong: Int? = null,
) {
    val place = rememberPlace("play", startSong?.let { "song:$it" } ?: "play")
    // The header & the title of the songs come before them
    val listState = rememberLazyListState(startSong?.let { 2 + it } ?: 0)
    val scope = rememberCoroutineScope()
    var focusedSong by remember { mutableIntStateOf(startSong ?: -1) }
    val far by remember { derivedStateOf { focusedSong >= BACK_TO_FIRST } }
    val first = remember { FocusRequester() }
    BackHandler(far) {
        scope.launch {
            listState.scrollToItem(1)
            first.tryRequestFocus()
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberNearSpec(40.dp)) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 48.dp),
            modifier = modifier.fillMaxSize().pageVeil(PageVeil.Movie).testTag("music_title"),
        ) {
            item("header") {
                Header(
                    title = title,
                    meta = meta,
                    overview = overview,
                    imageUrl = imageUrl,
                    favorite = favorite,
                    commands = commands,
                    place = place,
                    modifier =
                        Modifier.onFocusChanged {
                            if (it.hasFocus) {
                                focusedSong = -1
                                scope.launch { listState.animateScrollToItem(0) }
                            }
                        },
                )
            }
            songs?.let { list ->
                item("songs_title") { SectionTitle(list.title) }
                items(list.items.size, key = { "song_$it" }) { index ->
                    // Only what is shown is read: the list loads by pages
                    val song = list.items[index]
                    SongRow(
                        number = if (list.numbered) song?.data?.indexNumber else null,
                        title = song?.title.orEmpty(),
                        artist =
                            song
                                ?.data
                                ?.artists
                                ?.joinToString(", ")
                                ?.takeIf { list.showArtist },
                        time = song?.data?.runTimeTicks?.let { trackTime(it.ticks) },
                        playing = song != null && song.id == playingId,
                        queued = song != null && song.id in queuedIds,
                        onClick = { song?.let { list.onClick(index, it) } },
                        onLongClick = { song?.let { list.onLongClick(index, it) } },
                        onMore = { song?.let { list.onMore(index, it) } },
                        tag = "song_$index",
                        modifier =
                            place
                                .modifier("song:$index")
                                .onFocusChanged { if (it.hasFocus) focusedSong = index }
                                .then(if (index == 0) Modifier.focusRequester(first) else Modifier),
                    )
                }
            }
            val away = Modifier.padding(top = 14.dp).onFocusChanged { if (it.hasFocus) focusedSong = -1 }
            rows.forEach { row ->
                if (row.items.isNotEmpty()) item(row.key) { Cards(row, place, away) }
                // The extras of an album come after its music videos
                if (row.key == "music_videos" && extras.isNotEmpty()) {
                    item("extras") { Extras(extras, place, onExtra, away) }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = PlayerTheme.Content,
        fontSize = AppText.Heading,
        lineHeight = AppText.Heading * 1.2f,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 48.dp, end = 48.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun Header(
    title: String,
    meta: List<String>,
    overview: String?,
    imageUrl: String?,
    favorite: Boolean,
    commands: MusicCommands,
    place: Place,
    modifier: Modifier = Modifier,
) {
    val long = title.length > 26
    Column(modifier.fillMaxWidth().padding(start = 48.dp, end = 48.dp, top = 34.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Box(Modifier.size(HeaderImage).background(LocalPageColors.current.emptyImage, PlayerTheme.ImageShape)) {
                CoverImage(model = imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
            }
            Column(Modifier.widthIn(max = 540.dp).padding(top = 4.dp)) {
                Text(
                    text = title,
                    color = PlayerTheme.Content,
                    style = LocalTextStyle.current.merge(AppText.title(if (long) 36.sp else 46.sp)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString(" · "),
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Body,
                        lineHeight = AppText.BodyLine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp).testTag("music_meta"),
                    )
                }
                overview?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        color = PlayerTheme.Content,
                        fontSize = AppText.Body,
                        lineHeight = AppText.BodyLine,
                        maxLines = if (long) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 14.dp),
        ) {
            LongKey(
                label = stringResource(R.string.play),
                onClick = commands.onPlay,
                playIcon = true,
                modifier = place.modifier("play").testTag("music_play"),
            )
            val keys =
                buildList {
                    commands.onShuffle?.let {
                        add(
                            ActionKey(
                                R.drawable.personal_ic_shuffle,
                                stringResource(R.string.personal_key_shuffle),
                                "shuffle",
                                onClick = it,
                            ),
                        )
                    }
                    add(
                        ActionKey(
                            R.drawable.personal_ic_mix,
                            stringResource(R.string.instant_mix),
                            "instant_mix",
                            onClick = commands.onInstantMix,
                        ),
                    )
                    add(
                        ActionKey(
                            R.drawable.personal_ic_favorite,
                            stringResource(R.string.personal_key_favorite),
                            "favorite",
                            description = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
                            active = favorite,
                            activeIcon = R.drawable.personal_ic_favorite_filled,
                            onClick = commands.onFavorite,
                        ),
                    )
                    add(ActionKey(R.drawable.personal_ic_more, stringResource(R.string.more), "more", onClick = commands.onMore))
                }
            NamedKeys(keys.map { it.copy(modifier = place.modifier("key:${it.testTag}")) })
        }
    }
}

@Composable
private fun Cards(
    row: CardRow,
    place: Place,
    modifier: Modifier,
) {
    // Not the items themselves: reading them all would load them all
    val places = remember(row.items.size) { List(row.items.size) { it } }
    val height = if (row.shape == CardShape.POSTER) PosterHeight else CardSize
    val pixels = with(LocalDensity.current) { height.roundToPx() }
    MediaRow(title = row.title, items = places, key = { it }, modifier = modifier) { index, _, cardModifier ->
        val item = row.items[index]
        val ratio =
            when (row.shape) {
                CardShape.SQUARE -> AspectRatios.SQUARE
                CardShape.POSTER -> AspectRatios.TALL
                CardShape.OWN -> (item?.aspectRatio ?: AspectRatios.WIDE).coerceAtLeast(AspectRatios.MIN)
            }
        MediaCard(
            width = height * ratio,
            height = height,
            onClick = { item?.let(row.onClick) },
            onLongClick = { item?.let { row.onLongClick?.invoke(index, it) } },
            title = item?.name,
            subtitle = item?.data?.productionYear?.toString(),
            modifier = cardModifier.then(place.modifier("${row.key}:$index")).testTag("card_${row.key}_$index"),
        ) {
            val video = row.shape == CardShape.OWN
            ItemCardImage(
                item = item,
                name = item?.name,
                showOverlay = true,
                favorite = video && item?.favorite == true,
                watched = video && item?.played == true,
                unwatchedCount = 0,
                watchedPercent =
                    item
                        ?.data
                        ?.userData
                        ?.playedPercentage
                        .takeIf { video },
                numberOfVersions = 0,
                useFallbackText = false,
                fillHeight = pixels,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun Extras(
    extras: List<ExtrasItem>,
    place: Place,
    onClick: (ExtrasItem) -> Unit,
    modifier: Modifier,
) {
    MediaRow(
        title = stringResource(R.string.extras_title),
        items = extras,
        key = { "${it.type}_${it.title}" },
        modifier = modifier,
    ) { index, extra, cardModifier ->
        MediaCard(
            width = CardSize * (extra.aspectRatio ?: AspectRatios.WIDE).coerceAtLeast(AspectRatios.MIN),
            height = CardSize,
            onClick = { onClick(extra) },
            onLongClick = {},
            title = extra.title,
            subtitle = extra.subtitle,
            modifier = cardModifier.then(place.modifier("extras:$index")),
        ) {
            ItemCardImage(
                type = ItemCardImageType.UNKNOWN,
                imageUrl = extra.imageUrl,
                name = null,
                showOverlay = true,
                favorite = false,
                watched = extra.isPlayed,
                unwatchedCount = -1,
                watchedPercent = extra.playedPercentage,
                numberOfVersions = -1,
                useFallbackText = false,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
