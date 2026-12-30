package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: titles one under the other, for the playlists & the list layouts of the
 * libraries. At rest a row is only what it says: the white of the focus & the commands of a playlist
 * are on the row being used, the others keep quiet
 */

import com.github.damontecres.wholphin.ui.redesign.keyShaped
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.detail.music.MusicQueueMarker
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.TitleData
import com.github.damontecres.wholphin.ui.redesign.inWords
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.roundSeconds
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.spoilerFree
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.extensions.ticks
import java.util.UUID
import kotlin.time.Duration

private val DetailsWidth = 236.dp
private val DetailsGap = 28.dp

/** The rows stick out by this from the margins: what is in them lines up with the page */
private val RowPadding = 8.dp
private val RowHeight = 60.dp
private val DenseHeight = 44.dp
private val NumberWidth = 24.dp
private val CommandWidth = 62.dp
private const val WIDE = 16f / 9
private const val FAINT = .35f

/** Of a row while one of its commands has the focus */
private val InUse = Color.White.copy(alpha = .11f)

/** Something a row can do, beside opening its title */
@Stable
internal class RowCommand(
    val name: String,
    @param:DrawableRes val icon: Int,
    val label: Int,
    /** It keeps the focus also when it can do nothing, as moving up the item which has become the first */
    val enabled: (index: Int) -> Boolean = { true },
    /** What it did moves the item by this much: the focus goes along with it */
    val onClick: (index: Int, item: BaseItem) -> Int,
)

/** The command which is to have the focus, on a row where it may not be there yet */
private data class Wanted(
    val row: Int,
    val command: Int,
)

private class RowsState(
    val cards: MutableMap<Int, FocusRequester> = mutableMapOf(),
) {
    var wanted by mutableStateOf<Wanted?>(null)

    /** The room the commands take on the row which shows them */
    var commandsWidth by mutableIntStateOf(0)

    fun card(row: Int) = cards.getOrPut(row) { FocusRequester() }
}

/** What has the focus in a row: read only by what changes with it */
private class RowFocus {
    var card by mutableStateOf(false)
    var command by mutableStateOf(false)
    val any get() = card || command
}

/**
 * The rows are told apart by their place, so moving an item leaves the focus on the place it moves to.
 * Moving around composes no row: only the commands & the details at the side read the position
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TitleRows(
    content: LibraryListContent,
    viewOptions: ViewOptions,
    sortAndDirection: SortAndDirection,
    letterPosition: suspend (Char) -> Int,
    modifier: Modifier = Modifier,
    /** Whether the places say something, as in a playlist in its own order */
    numbered: Boolean = false,
    commands: List<RowCommand> = emptyList(),
    playingId: UUID? = null,
    queuedIds: Set<UUID> = emptySet(),
) {
    val items = content.items
    if (items.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyText() }
        return
    }
    val scope = rememberCoroutineScope()
    val rows = remember { RowsState() }
    val listState =
        rememberLazyListState(initialFirstVisibleItemIndex = Snapshot.withoutReadObservation { content.position() })
    var inside by remember { mutableStateOf(false) }
    val dense = viewOptions.type == ViewOptionsType.DENSE_LIST

    fun jumpTo(index: Int) {
        if (index !in items.indices) return
        scope.launch {
            listState.scrollToItem(index)
            if (!rows.card(index).tryRequestFocus()) {
                withFrameNanos {}
                rows.card(index).tryRequestFocus()
            }
        }
    }

    /** To the same command of another row, which shows it only then */
    fun toCommand(
        row: Int,
        command: Int,
        way: Int,
    ) {
        rows.wanted = Wanted(row, command)
        scope.launch {
            val info = listState.layoutInfo
            if (info.visibleItemsInfo.none { it.index == row }) {
                val size = (info.visibleItemsInfo.firstOrNull()?.size ?: 0) + info.mainAxisItemSpacing
                listState.scrollBy((size * way).toFloat())
            }
        }
    }

    val away by remember { derivedStateOf { content.position() > 0 } }
    BackHandler(inside && away) { jumpTo(0) }

    val letters = sortAndDirection.sort == ItemSortBy.SORT_NAME
    Row(
        modifier =
            modifier
                .fillMaxSize()
                .padding(
                    start = SideRoom - if (viewOptions.showDetails) 0.dp else RowPadding,
                    end = if (letters) SideRoom - LettersWidth else SideRoom - RowPadding,
                ),
    ) {
        if (viewOptions.showDetails) {
            TitleDetails(items, content.position, Modifier.width(DetailsWidth).fillMaxHeight())
            Box(Modifier.width(DetailsGap))
        }
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(viewOptions.spacing.dp.coerceAtLeast(4.dp)),
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(content.focusRequester)
                    .focusProperties {
                        onEnter = { rows.card(content.position().coerceIn(items.indices)).tryRequestFocus() }
                    }.onFocusChanged { inside = it.hasFocus }
                    .testTag("title_rows"),
        ) {
            itemsIndexed(items, contentType = { _, _ -> "item" }) { index, item ->
                TitleRow(
                    item = item,
                    index = index,
                    number = if (numbered) index + 1 else null,
                    dense = dense,
                    endsAt = !viewOptions.showDetails,
                    playing = item != null && item.id == playingId,
                    queued = item != null && item.id in queuedIds,
                    rows = rows,
                    commands = commands,
                    onClick = { item?.let { content.onClick(index, it) } },
                    onLongClick = { item?.let { content.onLongClick(index, it) } },
                    onPlay = { item?.let { content.onPlay(index, it) } },
                    onCommand = { command ->
                        item?.let {
                            val way = commands[command].onClick(index, it)
                            if (way != 0) toCommand(index + way, command, way)
                        }
                    },
                    onStep = { command, way ->
                        val next = index + way
                        (next in items.indices).also { if (it) toCommand(next, command, way) }
                    },
                    modifier = Modifier.onFocusChanged { if (it.hasFocus) content.onPosition(1, index) },
                )
            }
        }
        if (letters) {
            Box(Modifier.width(RowPadding))
            RowLetters(items, content.position, Modifier.align(Alignment.CenterVertically)) { letter ->
                scope.launchIO {
                    val index = letterPosition(letter)
                    withContext(WholphinDispatchers.Main) { jumpTo(index) }
                }
            }
        }
    }
}

@Composable
private fun RowLetters(
    items: List<BaseItem?>,
    position: () -> Int,
    modifier: Modifier,
    onClick: (Char) -> Unit,
) {
    val letters = stringResource(R.string.jump_letters)
    val first =
        items
            .getOrNull(position())
            ?.sortName
            ?.firstOrNull()
            ?.uppercaseChar()
    Letters(letters, first?.takeIf { it in 'A'..'Z' } ?: letters[0], onClick, modifier)
}

/** What the focused title is: the only part composed again when the focus moves */
@Composable
private fun TitleDetails(
    items: List<BaseItem?>,
    position: () -> Int,
    modifier: Modifier,
) {
    // Wholphin-Personal
    val item = items.getOrNull(position())?.let { spoilerFree(it) }
    Column(modifier.padding(top = 14.dp).testTag("row_details")) {
        if (item == null) return@Column
        DetailsTitle(item.title ?: item.name.orEmpty())
        if (!rememberRested(item.id.toString())) return@Column
        if (item.type == BaseItemKind.EPISODE) {
            item.name?.let {
                Text(
                    text = it,
                    color = PlayerTheme.Content,
                    fontSize = AppText.Body,
                    lineHeight = AppText.BodyLine,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        TitleData(item, Modifier.padding(top = 6.dp), maxLines = 3)
        endsAt(item)?.let {
            Text(text = it, color = PlayerTheme.ContentMuted, fontSize = AppText.Body, lineHeight = AppText.BodyLine)
        }
        item.data.overview?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                color = PlayerTheme.Content.copy(alpha = .88f),
                fontSize = AppText.Body,
                lineHeight = AppText.BodyLine,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp).weight(1f, fill = false),
            )
        }
    }
}

private val DetailsTitleSteps = listOf(AppText.TitleSmall, 28.sp, AppText.Heading)

/** Smaller before a word is broken or the third line is passed */
@Composable
private fun DetailsTitle(title: String) {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current
    val density = LocalDensity.current
    BoxWithConstraints {
        val width = constraints.maxWidth
        val size =
            remember(title, width, style, density) {
                DetailsTitleSteps.firstOrNull { step ->
                    val written = style.merge(AppText.title(step))
                    title.split(' ').all { measurer.measure(it, written, maxLines = 1, softWrap = false).size.width <= width } &&
                        measurer
                            .measure(title, written, constraints = Constraints(maxWidth = width))
                            .lineCount <= 3
                } ?: DetailsTitleSteps.last()
            }
        Text(
            text = title,
            color = PlayerTheme.Content,
            style = style.merge(AppText.title(size)),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("details_title"),
        )
    }
}

private fun lasts(item: BaseItem): Duration? =
    item.data.runTimeTicks
        ?.ticks
        ?.takeIf { it > Duration.ZERO && item.type != BaseItemKind.SERIES }

/** When it would end, started now. Not for a song */
@Composable
private fun endsAt(item: BaseItem): String? {
    val duration = lasts(item)?.takeIf { item.type != BaseItemKind.AUDIO } ?: return null
    val now by LocalClock.current.now
    return stringResource(R.string.ends_at, formatTime(LocalContext.current, now.toLocalTime().plusSeconds(duration.inWholeSeconds)))
}

/** One title on its whole line. With the focus on it, or on one of them, the commands are at its end */
@Composable
private fun TitleRow(
    item: BaseItem?,
    index: Int,
    number: Int?,
    dense: Boolean,
    endsAt: Boolean,
    playing: Boolean,
    queued: Boolean,
    rows: RowsState,
    commands: List<RowCommand>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit,
    onCommand: (Int) -> Unit,
    onStep: (command: Int, way: Int) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val height = if (dense) DenseHeight else RowHeight
    val focus = remember { RowFocus() }
    val requesters = remember(commands.size) { List(commands.size) { FocusRequester() } }
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                if (focus.command) drawOutline(PlayerTheme.RowShape.createOutline(size, layoutDirection, this), InUse)
            }
            .testTag("title_row_$index"),
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors = whiteOnFocus(PlayerTheme.Content),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            modifier =
                Modifier
                    .fillMaxSize()
                    .keyShaped()
                    .focusRequester(rows.card(index))
                    .onFocusChanged { focus.card = it.isFocused }
                    // The commands are over the row: the system would not find them beside it
                    .onKeyEvent {
                        if (it.key == towardsEnd && it.type == KeyEventType.KeyDown && requesters.isNotEmpty()) {
                            requesters.first().tryRequestFocus()
                            true
                        } else {
                            isPlayKeyUp(it).also { pressed -> if (pressed) onPlay() }
                        }
                    }.testTag("card_$index"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .layout { measurable, constraints ->
                            // Read here: the text leaves its room to the commands without being composed
                            val taken = if (focus.any) rows.commandsWidth else 0
                            val placeable =
                                measurable.measure(
                                    constraints.copy(
                                        minWidth = 0,
                                        maxWidth = (constraints.maxWidth - taken).coerceAtLeast(0),
                                    ),
                                )
                            layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(0, 0) }
                        }.padding(horizontal = RowPadding),
            ) {
                number?.let {
                    Text(
                        text = "$it",
                        color = LocalContentColor.current.copy(alpha = .65f),
                        fontSize = AppText.Note,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 12.dp).widthIn(min = NumberWidth),
                    )
                }
                val imageHeight = height - 8.dp
                WideImage(item, imageHeight * WIDE, imageHeight)
                RowText(item, dense, endsAt, focus, Modifier.padding(start = 14.dp).weight(1f))
                if (item?.type == BaseItemKind.AUDIO) MusicQueueMarker(isPlaying = playing, isQueued = queued)
            }
        }
        if (commands.isNotEmpty()) {
            RowCommands(
                index = index,
                dense = dense,
                focus = focus,
                rows = rows,
                requesters = requesters,
                commands = commands,
                onCommand = onCommand,
                onStep = onStep,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

/** The title with its signs, then what is to know about it: on one line in the dense rows */
@Composable
private fun RowText(
    item: BaseItem?,
    dense: Boolean,
    endsAt: Boolean,
    focus: RowFocus,
    modifier: Modifier,
) {
    // Wholphin-Personal: "No spoilers", only what is shown
    @Suppress("NAME_SHADOWING")
    val item = item?.let { spoilerFree(it) }
    val resources = LocalResources.current
    val left =
        item
            ?.data
            ?.userData
            ?.unplayedItemCount
            ?.takeIf { it > 0 && item.type != BaseItemKind.EPISODE }
    val toWatch = left?.let { stringResource(R.string.personal_left_to_watch, it) }
    val note =
        remember(item, resources, toWatch) {
            val time =
                item?.let(::lasts)?.let {
                    if (item.type == BaseItemKind.AUDIO) resources.formatDuration(it.roundSeconds) else resources.inWords(it)
                }
            listOfNotNull(item?.subtitle?.takeIf { it.isNotBlank() }, time, toWatch).joinToString(DATA_SEPARATOR)
        }
    val title: @Composable (Modifier) -> Unit = {
        Text(
            text = item?.title.orEmpty(),
            fontSize = AppText.Body,
            lineHeight = AppText.Body * 1.25f,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = it,
        )
    }
    if (dense) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            title(Modifier.weight(1f, fill = false))
            Signs(item)
            Note(note, Modifier.padding(start = 12.dp))
        }
    } else {
        Column(modifier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f, fill = false))
                Signs(item)
            }
            if (endsAt && item != null) NoteWithEnd(note, item, focus) else Note(note)
        }
    }
}

/** Without the details at the side the focused row says it */
@Composable
private fun NoteWithEnd(
    note: String,
    item: BaseItem,
    focus: RowFocus,
) {
    val end = if (focus.any) endsAt(item) else null
    Note(listOfNotNull(note.takeIf { it.isNotEmpty() }, end).joinToString(DATA_SEPARATOR))
}

@Composable
private fun Note(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = LocalContentColor.current.copy(alpha = .65f),
        fontSize = AppText.Note,
        lineHeight = AppText.NoteLine,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun Signs(item: BaseItem?) {
    if (item?.favorite == true) Sign(R.drawable.personal_ic_favorite_filled, R.string.personal_key_favorite)
    if (item?.played == true) Sign(R.drawable.personal_ic_watched, R.string.player_watched)
}

@Composable
private fun Sign(
    @DrawableRes icon: Int,
    description: Int,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = stringResource(description),
        tint = LocalContentColor.current.copy(alpha = .8f),
        modifier = Modifier.padding(start = 8.dp).size(15.dp),
    )
}

/** An image for a wide place, & whether it fills it */
internal data class WideUrl(
    val url: String?,
    val fills: Boolean,
)

/**
 * The wide image of a title, else its backdrop, else the poster: whole, since cut to this shape it
 * would say nothing. What is wide of its own, such as an episode, has its own image
 */
internal fun wideImage(
    service: ImageUrlService,
    item: BaseItem,
    heightPx: Int,
    blur: Boolean = false,
): WideUrl {
    item.imageUrlOverride?.takeUnless { blur }?.let { return WideUrl(it, false) }
    val data = item.data
    val hasPrimary = ImageType.PRIMARY in data.imageTags.orEmpty()
    val wide = (item.aspectRatio ?: 0f) >= 1.3f || item.type == BaseItemKind.EPISODE

    fun url(type: ImageType) = service.getItemImageUrl(item, type, fillHeight = heightPx, useSeriesForPrimary = false, blur = blur)
    val type =
        when {
            hasPrimary && wide -> ImageType.PRIMARY

            ImageType.THUMB in data.imageTags.orEmpty() -> ImageType.THUMB

            !data.backdropImageTags.isNullOrEmpty() -> ImageType.BACKDROP

            // Of the series
            item.type == BaseItemKind.EPISODE && !data.parentBackdropImageTags.isNullOrEmpty() -> ImageType.BACKDROP

            else -> null
        }
    return if (type != null) WideUrl(url(type), true) else WideUrl(url(ImageType.PRIMARY), false)
}

@Composable
private fun WideImage(
    item: BaseItem?,
    width: Dp,
    height: Dp,
) {
    val service = LocalImageUrlService.current
    val pixels = with(LocalDensity.current) { height.roundToPx() }
    // Wholphin-Personal
    val blur = LocalSpoilers.current.hides(item)
    val image = remember(item, pixels, blur) { item?.let { wideImage(service, it, pixels, blur) } }
    Box(
        Modifier
            .size(width, height)
            .clip(PlayerTheme.ImageShape)
            .background(LocalPageColors.current.emptyImage),
    ) {
        AsyncImage(
            model = image?.url,
            contentDescription = null,
            contentScale = if (image?.fills == true) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** The keys to move the item & its menu. They are there only with the focus in the row */
@Composable
private fun RowCommands(
    index: Int,
    dense: Boolean,
    focus: RowFocus,
    rows: RowsState,
    requesters: List<FocusRequester>,
    commands: List<RowCommand>,
    onCommand: (Int) -> Unit,
    onStep: (command: Int, way: Int) -> Boolean,
    modifier: Modifier,
) {
    val wanted by remember(index) { derivedStateOf { rows.wanted?.takeIf { it.row == index } } }
    if (!focus.any && wanted == null) return
    wanted?.let {
        LaunchedEffect(it) {
            val requester = requesters.getOrNull(it.command)
            if (requester?.tryRequestFocus() != true) {
                withFrameNanos {}
                requester?.tryRequestFocus()
            }
            if (rows.wanted == it) rows.wanted = null
        }
    }
    val content = if (focus.card) PlayerTheme.FocusContent else PlayerTheme.Content
    val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            modifier
                .onSizeChanged { rows.commandsWidth = it.width }
                .onFocusChanged { focus.command = it.hasFocus }
                .padding(horizontal = RowPadding),
    ) {
        commands.forEachIndexed { at, command ->
            CommandKey(
                command = command,
                enabled = command.enabled(index),
                content = content,
                dense = dense,
                onClick = { if (command.enabled(index)) onCommand(at) },
                modifier =
                    Modifier
                        .focusRequester(requesters[at])
                        .onPreviewKeyEvent {
                            if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when {
                                it.key == towardsStart && at == 0 -> rows.card(index).tryRequestFocus()
                                it.key == Key.DirectionUp -> onStep(at, -1)
                                it.key == Key.DirectionDown -> onStep(at, 1)
                                else -> false
                            }
                        }.testTag("${command.name}_$index"),
            )
        }
    }
}

@Composable
private fun CommandKey(
    command: RowCommand,
    enabled: Boolean,
    content: Color,
    dense: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = whiteOnFocus(content),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.keyShaped(),
    ) {
        val icon: @Composable () -> Unit = {
            Icon(painterResource(command.icon), contentDescription = null, modifier = Modifier.size(if (dense) 16.dp else 20.dp))
        }
        val label: @Composable () -> Unit = {
            Text(
                text = stringResource(command.label),
                fontSize = AppText.Note,
                lineHeight = AppText.Note * 1.15f,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        val shown = Modifier.alpha(if (enabled) 1f else FAINT)
        if (dense) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = shown.height(34.dp).padding(horizontal = 8.dp),
            ) {
                icon()
                label()
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                modifier = shown.height(46.dp).widthIn(min = CommandWidth).padding(horizontal = 8.dp),
            ) {
                icon()
                label()
            }
        }
    }
}

@Composable
private fun whiteOnFocus(content: Color) =
    ClickableSurfaceDefaults.colors(
        containerColor = Color.Transparent,
        contentColor = content,
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )
