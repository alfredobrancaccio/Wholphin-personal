package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the Discover tab. It looks & moves like the new Home: the story of the
 * focused card above the rows, the backdrop behind, no commands. The rows & what OK does are the app's.
 * Home's StoryRows takes Jellyfin items, so the rows here are its own, with its measures & times
 */

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DiscoverFilter
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.DiscoverRating
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.Genre
import com.github.damontecres.wholphin.ui.components.QuickDetails
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.discover.DiscoverFocusedItem
import com.github.damontecres.wholphin.ui.discover.DiscoverRowData
import com.github.damontecres.wholphin.ui.discover.DiscoverState
import com.github.damontecres.wholphin.ui.discover.SeerrDiscoverViewModel
import com.github.damontecres.wholphin.ui.discover.discoverGenreTitle
import com.github.damontecres.wholphin.ui.discover.toInt
import com.github.damontecres.wholphin.ui.listToDotString
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.FocusRow
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.Logos
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.Motion
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.StayingSpec
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.home.BACKDROP_REST_MS
import com.github.damontecres.wholphin.ui.redesign.home.StoryTop
import com.github.damontecres.wholphin.ui.redesign.home.storyFit
import com.github.damontecres.wholphin.ui.redesign.home.storyRowsMetrics
import com.github.damontecres.wholphin.ui.redesign.logoSize
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.rememberRowScroll
import com.github.damontecres.wholphin.ui.redesign.uniqueKeys
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.DiscoverRequestType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val ROW_MOVE_MS = 280

/** Placeholders while a row loads */
private const val PLACEHOLDERS = 6

/** Under the tabs: where the story starts while they are shown */
internal val StoryTopUnderTabs = 84.dp

private sealed interface Entry {
    val key: String

    data class Title(
        val item: DiscoverItem,
    ) : Entry {
        override val key get() = "${item.type}_${item.id}"
    }

    data class Kind(
        val genre: Genre,
        val type: SeerrItemType,
    ) : Entry {
        override val key get() = "genre_${genre.id}"
    }

    data object ViewMore : Entry {
        override val key get() = "view_more"
    }
}

private class Row(
    val title: String,
    val state: DataLoadingState<List<Entry>>,
    val genres: Boolean = false,
    val type: DiscoverRequestType = DiscoverRequestType.UNKNOWN,
) {
    val entries: List<Entry> get() = (state as? DataLoadingState.Success)?.data.orEmpty()
}

/** The rows of the app's page, in its order */
@Composable
private fun rows(state: DiscoverState): List<Row> {
    fun titles(data: DiscoverRowData): DataLoadingState<List<Entry>> =
        when (val items = data.items) {
            is DataLoadingState.Success -> DataLoadingState.Success(items.data.map { Entry.Title(it) } + Entry.ViewMore)
            is DataLoadingState.Error -> items
            DataLoadingState.Loading -> DataLoadingState.Loading
            DataLoadingState.Pending -> DataLoadingState.Pending
        }

    fun genres(
        data: DataLoadingState<List<Genre>>,
        type: SeerrItemType,
    ): DataLoadingState<List<Entry>> =
        when (data) {
            is DataLoadingState.Success -> DataLoadingState.Success(data.data.map { Entry.Kind(it, type) })
            is DataLoadingState.Error -> data
            DataLoadingState.Loading -> DataLoadingState.Loading
            DataLoadingState.Pending -> DataLoadingState.Pending
        }

    val trending = stringResource(R.string.trending)
    val movies = stringResource(R.string.movies_title)
    val movieGenres = stringResource(R.string.genres_in, movies)
    val upcomingMovies = stringResource(R.string.upcoming_movies)
    val tv = stringResource(R.string.tv_shows_title)
    val tvGenres = stringResource(R.string.genres_in, tv)
    val upcomingTv = stringResource(R.string.upcoming_tv)
    return remember(state, trending) {
        listOf(
            Row(trending, titles(state.trending), type = DiscoverRequestType.TRENDING),
            Row(movies, titles(state.movies), type = DiscoverRequestType.DISCOVER_MOVIES),
            Row(movieGenres, genres(state.movieGenres, SeerrItemType.MOVIE), genres = true),
            Row(upcomingMovies, titles(state.upcomingMovies), type = DiscoverRequestType.UPCOMING_MOVIES),
            Row(tv, titles(state.tv), type = DiscoverRequestType.DISCOVER_TV),
            Row(tvGenres, genres(state.tvGenres, SeerrItemType.TV), genres = true),
            Row(upcomingTv, titles(state.upcomingTv), type = DiscoverRequestType.UPCOMING_TV),
        )
    }
}

/** Each row's card, kept while another page is open */
private val columnsSaver =
    listSaver<SnapshotStateMap<Int, Int>, Int>(
        save = { columns -> columns.entries.flatMap { listOf(it.key, it.value) } },
        restore = { list -> mutableStateMapOf<Int, Int>().also { columns -> list.chunked(2).forEach { columns[it[0]] = it[1] } } },
    )

private class RowsFocus {
    val entries = mutableMapOf<Int, FocusRequester>()
    val lists = mutableMapOf<Int, LazyListState>()
    var inRows by mutableStateOf(false)
    var lastStep = 0L

    fun entry(row: Int) = entries.getOrPut(row) { FocusRequester() }
}

/**
 * @param showTabs whether the tabs are over the story
 * @param tabs where ↑ goes from the first row
 * @param content where ↓ from the tabs comes: the card which had the focus
 * @param moved whether the user has pressed a key on the page: until then the focus goes to the
 * first row with something, also if it is late
 * @param onAtTop whether the first row is the active one
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun DiscoverRowsTab(
    viewModel: SeerrDiscoverViewModel,
    showLogos: Boolean,
    showTabs: Boolean,
    tabs: FocusRequester,
    content: FocusRequester,
    moved: () -> Boolean,
    onAtTop: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val rows = rows(state)
    val columns = rememberSaveable(saver = columnsSaver) { mutableStateMapOf<Int, Int>() }
    var active by rememberSaveable { mutableStateOf(-1) }
    val focus = remember { RowsFocus() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // A genre row with no genres has nothing to show, the others have at least "View more"
    val shown = rows.indices.filter { !(rows[it].genres && rows[it].state is DataLoadingState.Success && rows[it].entries.isEmpty()) }
    val currentShown by rememberUpdatedState(shown)
    val currentRows by rememberUpdatedState(rows)

    fun count(row: Int) = currentRows[row].entries.size.coerceAtLeast(1)

    fun column(row: Int) = (columns[row] ?: 0).coerceIn(0, count(row) - 1)

    fun moveTo(row: Int) {
        active = row
        scope.launch {
            val index = currentShown.indexOf(row)
            if (index >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                listState.scrollToItem(index)
                withFrameNanos {}
            }
            // Its card has to be there to take the focus
            val list = focus.lists[row]
            val at = column(row)
            val cards = list?.layoutInfo?.visibleItemsInfo.orEmpty()
            if (list != null && cards.isNotEmpty() && cards.none { it.index == at }) {
                list.scrollToItem((at - 1).coerceAtLeast(0))
            }
            repeat(3) {
                withFrameNanos {}
                if (focus.entry(row).tryRequestFocus()) return@launch
            }
        }
    }

    LaunchedEffect(active, shown) {
        onAtTop(active < 0 || active == shown.firstOrNull())
    }

    // The active row goes to its height
    LaunchedEffect(listState) {
        var placed = false
        snapshotFlow { currentShown.indexOf(active) }.collectLatest { index ->
            if (index < 0) return@collectLatest
            val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
            if (info == null || !placed) {
                listState.scrollToItem(index)
                placed = true
            } else if (info.offset != 0) {
                listState.animateScrollBy(info.offset.toFloat(), tween(ROW_MOVE_MS, easing = LinearOutSlowInEasing))
            }
        }
    }

    // Read before the rows change: a card which goes takes the focus with it
    val hadFocus = remember(rows) { Snapshot.withoutReadObservation { focus.inRows } }
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(rows) {
        if (!started) {
            val returning = active >= 0
            val row = if (returning) active else shown.firstOrNull { rows[it].entries.isNotEmpty() }
            if (row != null && row in shown && (returning || !moved())) {
                started = true
                moveTo(row)
            } else if (row == null) {
                // Nothing yet: the tabs hold the focus, so that the menu & Back work
                if (!moved()) tabs.tryRequestFocus()
            } else {
                started = true
            }
        } else if (hadFocus && active in shown) {
            withFrameNanos {}
            if (!focus.inRows) moveTo(active)
        }
    }

    val fontScale = LocalDensity.current.fontScale
    val margin = LocalStartMargin.current
    val storyTop by animateDpAsState(if (showTabs) StoryTopUnderTabs else StoryTop, tween(ROW_MOVE_MS))
    BoxWithConstraints(modifier.fillMaxSize()) {
        val tallest = mediaRowHeight(Cards.height2x3, true, fontScale)
        val rowTop = storyRowsMetrics(maxHeight, tallest, fontScale).rowTop
        val room = (rowTop - storyTop - 8.dp).coerceAtLeast(0.dp)

        ToldStory(
            viewModel = viewModel,
            row = { rows.getOrNull(active) },
            column = { if (active in rows.indices) column(active) else 0 },
            room = room,
            showLogos = showLogos,
            modifier = Modifier.padding(start = margin, top = storyTop).height(room),
        )

        CompositionLocalProvider(LocalBringIntoViewSpec provides StayingSpec) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = rowTop, bottom = maxHeight - rowTop),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .testTag("discover_rows")
                        .onFocusChanged { focus.inRows = it.hasFocus }
                        .focusRequester(content)
                        .focusProperties { onEnter = { focus.entry(active.coerceAtLeast(0)).tryRequestFocus() } }
                        .focusGroup()
                        .onPreviewKeyEvent {
                            val up = it.key == Key.DirectionUp
                            if ((!up && it.key != Key.DirectionDown) || it.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }
                            val event = it.nativeKeyEvent
                            if (event.repeatCount > 0 && event.eventTime - focus.lastStep < Motion.CARD_REPEAT_MS) {
                                return@onPreviewKeyEvent true
                            }
                            focus.lastStep = event.eventTime
                            val next = currentShown.getOrNull(currentShown.indexOf(active) + if (up) -1 else 1)
                            if (next != null) {
                                moveTo(next)
                            } else if (up) {
                                tabs.tryRequestFocus()
                            }
                            true
                        },
            ) {
                itemsIndexed(shown, key = { _, row -> row }) { index, row ->
                    val data = currentRows.getOrNull(row) ?: return@itemsIndexed
                    val rowList = rememberLazyListState()
                    focus.lists[row] = rowList
                    DiscoverStoryRow(
                        index = row,
                        row = data,
                        listState = rowList,
                        showLogos = showLogos,
                        entry = focus.entry(row),
                        entryColumn = { column(row) },
                        onFocus = { at ->
                            active = row
                            columns[row] = at
                        },
                        onClick = { entry ->
                            active = row
                            viewModel.navigationManager.navigateTo(destination(entry, data))
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = RedesignTokens.RowGap)
                                // A row left behind fades away as it goes up
                                .graphicsLayer {
                                    val offset =
                                        listState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.index == index }
                                            ?.offset ?: 0
                                    alpha = if (offset >= 0) 1f else (1f + offset / (size.height / 2)).coerceIn(0f, 1f)
                                },
                    )
                }
            }
        }
    }
}

/** What OK does, as on the app's page */
private fun destination(
    entry: Entry,
    row: Row,
): Destination =
    when (entry) {
        is Entry.Title -> {
            entry.item.destination
        }

        is Entry.Kind -> {
            Destination.DiscoverMoreResult(
                type =
                    if (entry.type == SeerrItemType.MOVIE) {
                        DiscoverRequestType.DISCOVER_MOVIES
                    } else {
                        DiscoverRequestType.DISCOVER_TV
                    },
                initialFilter = DiscoverFilter(genreIds = listOf(entry.genre.id.toInt())),
                titleOverride = discoverGenreTitle(entry.genre.name, entry.type),
                startIndex = 0,
            )
        }

        Entry.ViewMore -> {
            Destination.DiscoverMoreResult(type = row.type)
        }
    }

@Composable
private fun DiscoverStoryRow(
    index: Int,
    row: Row,
    listState: LazyListState,
    showLogos: Boolean,
    entry: FocusRequester,
    entryColumn: () -> Int,
    onFocus: (Int) -> Unit,
    onClick: (Entry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = row.entries
    val margin = LocalStartMargin.current
    Column(modifier.testTag("row_$index")) {
        Text(
            text = row.title,
            color = PlayerTheme.Content,
            fontSize = PlayerTheme.TitleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(RedesignTokens.RowTitleHeight).padding(horizontal = margin),
        )
        if (row.state !is DataLoadingState.Success || entries.isEmpty()) {
            Placeholders(
                index = index,
                error = row.state as? DataLoadingState.Error,
                modifier =
                    Modifier
                        .focusRequester(entry)
                        .onFocusChanged { if (it.isFocused) onFocus(0) },
            )
            return@Column
        }
        val width = Cards.height2x3 * AspectRatios.TALL
        val density = LocalDensity.current
        val (widthPx, heightPx) = with(density) { width.roundToPx() to Cards.height2x3.roundToPx() }
        val logos = remember(entries, showLogos) { entries.map { e -> (e as? Entry.Title)?.item?.logoUrl.takeIf { showLogos } } }
        if (logos.any { it != null }) {
            val context = LocalContext.current
            val posters =
                remember(entries, widthPx, heightPx) {
                    entries.map { e -> (e as? Entry.Title)?.let { posterUrl(it.item.posterUrl, widthPx, heightPx) } }
                }
            LaunchedEffect(logos) { Logos.prefetch(context, listState, logos, posters, logoSize(density)) }
        }
        val scroll = rememberRowScroll(listState)
        val keys = remember(entries) { uniqueKeys(entries.map { it.key }) }
        // Home's rows: the card which takes the focus is the remembered one, not the first
        FocusRow(
            scroll = scroll,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = margin, vertical = RedesignTokens.FocusOutline),
        ) {
            items(entries.size, key = { keys[it] }) { column ->
                val item = entries[column]
                // Seen only by the card which gains or loses the place
                val isEntry by remember(column) { derivedStateOf { column == entryColumn() } }
                val card =
                    scroll
                        .element(column)
                        .then(if (isEntry) Modifier.focusRequester(entry) else Modifier)
                        .onFocusChanged { if (it.isFocused) onFocus(column) }
                        .testTag("card_${index}_$column")
                when (item) {
                    is Entry.Title -> {
                        DiscoverCard(
                            item = item.item,
                            width = width,
                            height = Cards.height2x3,
                            onClick = { onClick(item) },
                            modifier = card,
                        )
                    }

                    is Entry.Kind -> {
                        GenreTile(item.genre, onClick = { onClick(item) }, modifier = card)
                    }

                    Entry.ViewMore -> {
                        ViewMoreTile(width, onClick = { onClick(item) }, modifier = card)
                    }
                }
            }
        }
    }
}

/** A genre: its picture with the name over it */
@Composable
private fun GenreTile(
    genre: Genre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MediaCard(
        width = Cards.heightEpisode * AspectRatios.WIDE,
        height = Cards.heightEpisode,
        onClick = onClick,
        onLongClick = {},
        showLabels = false,
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
            if (genre.imageUrl != null) {
                AsyncImage(
                    model = genre.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().background(PlayerTheme.Surface.copy(alpha = .4f)).padding(8.dp),
            ) {
                Text(
                    text = genre.name,
                    color = PlayerTheme.Content,
                    fontSize = PlayerTheme.TitleSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ViewMoreTile(
    width: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MediaCard(
        width = width,
        height = Cards.height2x3,
        onClick = onClick,
        onLongClick = {},
        title = stringResource(R.string.view_more),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Icon(
                painter = painterResource(R.drawable.personal_ic_chevron),
                contentDescription = stringResource(R.string.view_more),
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

/** While loading, or after an error: cards of the right size, the first one takes the focus */
@Composable
private fun Placeholders(
    index: Int,
    error: DataLoadingState.Error?,
    modifier: Modifier = Modifier,
) {
    val height = Cards.height2x3
    val width = height * AspectRatios.TALL
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(horizontal = LocalStartMargin.current, vertical = RedesignTokens.FocusOutline),
    ) {
        MediaCard(
            // The message of an error needs room to be read
            width = if (error != null) width * 4 else width,
            height = height,
            onClick = {},
            onLongClick = {},
            showLabels = false,
            modifier = modifier.testTag("card_${index}_0"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
            ) {
                Text(
                    text = error?.localizedMessage ?: stringResource(R.string.loading),
                    color = if (error != null) MaterialTheme.colorScheme.error else PlayerTheme.ContentMuted,
                    fontSize = PlayerTheme.BodySize,
                    textAlign = TextAlign.Center,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (error == null) {
            repeat(PLACEHOLDERS - 1) {
                Box(
                    Modifier
                        .size(width, height)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f),
                            RoundedCornerShape(RedesignTokens.ImageRadius),
                        ),
                )
            }
        }
    }
}

/** The story & the backdrop of the focused card: only they follow every move */
@Composable
private fun ToldStory(
    viewModel: SeerrDiscoverViewModel,
    row: () -> Row?,
    column: () -> Int,
    room: Dp,
    showLogos: Boolean,
    modifier: Modifier = Modifier,
) {
    val entry = row()?.entries?.getOrNull(column())
    val focused =
        remember(entry) {
            when (entry) {
                is Entry.Title -> {
                    DiscoverFocusedItem.Item(entry.item)
                }

                is Entry.Kind -> {
                    DiscoverFocusedItem.Genre(
                        id = entry.genre.id.toInt(),
                        name = entry.genre.name,
                        type = entry.type,
                        backDropUrl = entry.genre.imageUrl,
                    )
                }

                else -> {
                    null
                }
            }
        }
    // The backdrop & the ratings are asked once the focus rests
    LaunchedEffect(entry?.key) {
        focused?.let {
            delay(BACKDROP_REST_MS)
            viewModel.updateBackdrop(it)
        }
    }
    Box(modifier.testTag("discover_story")) {
        when (entry) {
            is Entry.Title -> {
                TitleStory(viewModel, entry.item, room, showLogos)
            }

            is Entry.Kind -> {
                NameStory(entry.genre.name, room)
            }

            Entry.ViewMore -> {
                NameStory(stringResource(R.string.view_more), room)
            }

            null -> {}
        }
    }
}

@Composable
private fun NameStory(
    name: String,
    room: Dp,
) {
    Story(title = name, compact = true, level = storyFit(room, false).level, kicker = "")
}

@Composable
private fun TitleStory(
    viewModel: SeerrDiscoverViewModel,
    item: DiscoverItem,
    room: Dp,
    showLogos: Boolean,
) {
    val fit = storyFit(room, false)
    // The title at once, the rest once the focus rests
    val rested = rememberRested("${item.type}_${item.id}")
    Story(
        title = item.title.orEmpty(),
        compact = true,
        level = fit.level,
        kicker = "",
        logoUrl = item.logoUrl.takeIf { showLogos },
        plot = item.overview.takeIf { rested },
        plotLines = fit.plotLines,
        details =
            if (rested) {
                { Ratings(viewModel, item) }
            } else {
                null
            },
    )
}

/** Year & ratings on one line: the ratings arrive later and go at its end, nothing moves */
@Composable
private fun Ratings(
    viewModel: SeerrDiscoverViewModel,
    item: DiscoverItem,
) {
    val ratings by viewModel.rating.collectAsState()
    val rating: DiscoverRating? = ratings[item.id]
    val text =
        remember(item, rating) {
            listToDotString(
                listOfNotNull(item.releaseDate?.year?.toString()),
                rating?.audienceRating,
                rating?.criticRating?.toFloat(),
            )
        }
    QuickDetails(
        details =
            com.github.damontecres.wholphin.data.model
                .QuickDetailsData(text),
        timeRemaining = null,
        textStyle = MaterialTheme.typography.titleSmall,
    )
}
