package com.github.damontecres.wholphin.ui.redesign.home
/*
 * Rows of cards with the story of the focused one above them: Home, and any page with the same rows.
 * It takes what HomePageContent takes
 */

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.personal.seriesKey
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.redesign.FocusLevel
import com.github.damontecres.wholphin.ui.redesign.LocalPageScroll
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.Motion
import com.github.damontecres.wholphin.ui.redesign.PageFocusTarget
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SectionNamePadding
import com.github.damontecres.wholphin.ui.redesign.StayingSpec
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.rememberCardListState
import com.github.damontecres.wholphin.ui.redesign.rememberPageScroll
import com.github.damontecres.wholphin.ui.redesign.rememberRowsListState
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Each row's card. One state for each row, so a move is seen only by who looks at that row */
private class Columns {
    private val rows = mutableMapOf<Int, MutableIntState>()

    fun of(row: Int) = rows.getOrPut(row) { mutableIntStateOf(0) }

    operator fun get(row: Int): Int = of(row).intValue

    operator fun set(
        row: Int,
        column: Int,
    ) {
        of(row).intValue = column
    }

    companion object {
        /** Kept while another page is open */
        val Saver =
            listSaver<Columns, Int>(
                save = { columns -> columns.rows.flatMap { listOf(it.key, it.value.intValue) } },
                restore = { list -> Columns().also { columns -> list.chunked(2).forEach { columns[it[0]] = it[1] } } },
            )
    }
}

/** Where the focus is & what it remembers, kept between recompositions */
private class RowsFocus(
    val columns: Columns,
    private val focused: MutableState<String?>,
    private val series: MutableState<String?>,
) {
    val entries = mutableMapOf<Int, FocusRequester>()
    val lists = mutableMapOf<Int, LazyListState>()
    var inRows by mutableStateOf(false)
    var focusedId: String?
        get() = Snapshot.withoutReadObservation { focused.value }
        set(value) {
            focused.value = value
        }

    /** Wholphin-Personal: the series of the focused card: its episode may change with an update */
    var focusedSeries: String?
        get() = Snapshot.withoutReadObservation { series.value }
        set(value) {
            series.value = value
        }

    /**
     * Where the focused card is in [items], or else the card of its series closest to [column], or null
     * if neither is there
     */
    fun findIn(
        items: List<BaseItem?>?,
        column: Int,
    ): Int? =
        focusedId
            ?.let { id -> items?.indexOfFirst { it?.id?.toString() == id } }
            ?.takeIf { it >= 0 }
            ?: focusedSeries?.let { key ->
                items
                    ?.indices
                    ?.filter { items[it]?.data?.seriesKey?.toString() == key }
                    ?.minByOrNull { kotlin.math.abs(it - column) }
            }

    var started = false

    /** Whether the page has the focus on the place of titles still to come */
    var waiting = false

    /** Takes the focus to a row as soon as it is on screen */
    var arriving: Job? = null

    fun entry(row: Int) = entries.getOrPut(row) { FocusRequester() }
}

/** A row is on screen well before these */
private const val ARRIVING_FRAMES = 60

private val HomeRowLoadingState.isEmptySuccess get() = this is HomeRowLoadingState.Success && items.isEmpty()

/**
 * @param header the name of the section, above the story. It takes the modifier, so ↑ from the first
 * row reaches it & ↓ comes back. Without it ↑ leaves the rows as usual
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StoryRows(
    homeRows: List<HomeRowLoadingState>,
    position: RowColumn,
    onFocusPosition: (RowColumn) -> Unit,
    onClickItem: (RowColumn, BaseItem) -> Unit,
    onLongClickItem: (RowColumn, BaseItem) -> Unit,
    onClickPlay: (RowColumn, BaseItem) -> Unit,
    showClock: Boolean,
    onUpdateBackdrop: (BaseItem) -> Unit,
    showLogo: Boolean,
    showViewMore: Boolean,
    modifier: Modifier = Modifier,
    loadingState: LoadingState? = null,
    listState: LazyListState = rememberRowsListState(),
    takeFocus: Boolean = true,
    showEmptyRows: Boolean = false,
    onClickViewMore: (RowColumn, HomeRowLoadingState.Success) -> Unit = { _, _ -> },
    onRetry: () -> Unit = {},
    header: (@Composable (Modifier) -> Unit)? = null,
    featured: List<BaseItem> = emptyList(),
    featuredActions: FeaturedActions? = null,
    /** They are about to come: their place is kept */
    featuredWaiting: Boolean = false,
    featuredLabel: @Composable (BaseItem) -> FeaturedReason? = { null },
    /** How long each featured title stays, see [FeaturedFilters.seconds] */
    featuredSeconds: Int = FEATURED_SECONDS,
    /** Another one for other titles, which start from the first. 0 while they are not known */
    featuredDraw: Int = 0,
    places: RowPlaces = RowPlaces.Home,
    /** The row the page goes to without having the focus, such as in a preview. Null to leave it be */
    follow: Int? = null,
) {
    val columns = rememberSaveable(saver = Columns.Saver) { Columns() }
    val focused = rememberSaveable { mutableStateOf<String?>(null) }
    val focusedSeries = rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { RowsFocus(columns, focused, focusedSeries) }
    val scope = rememberCoroutineScope()
    val headerRequester = remember { FocusRequester() }
    // The featured titles, the first row of the page: where it starts
    val hasBand = (featured.isNotEmpty() || featuredWaiting) && featuredActions != null
    val bandRequester = remember { FocusRequester() }
    var onBand by rememberSaveable { mutableStateOf(hasBand && position.row < 0) }
    var bandItem by rememberSaveable { mutableStateOf<String?>(null) }
    var bandAt by rememberSaveable { mutableIntStateOf(0) }
    var seenDraw by rememberSaveable { mutableIntStateOf(featuredDraw) }
    if (featuredDraw != 0 && seenDraw != featuredDraw) {
        seenDraw = featuredDraw
        bandItem = null
        bandAt = 0
    }
    val bandIndex =
        featured.indexOfFirst { it.id.toString() == bandItem }.takeIf { it >= 0 }
            ?: bandAt.coerceIn(0, (featured.size - 1).coerceAtLeast(0))
    val lift by animateFloatAsState(if (onBand) 1f else 0f, tween(Motion.MOVE_MS), label = "featured")
    // The rows on screen, by their place in the page's ones
    val shown =
        remember(homeRows, showEmptyRows) {
            homeRows.indices.filter { showEmptyRows || !homeRows[it].isEmptySuccess }
        }
    var active by rememberSaveable { mutableIntStateOf(position.row) }
    var column by rememberSaveable { mutableIntStateOf(position.column.coerceAtLeast(0)) }
    // Not observed: a move must not recompose all the rows
    Snapshot.withoutReadObservation {
        if (follow != null && follow != active && follow in shown) {
            active = follow
            column = focus.columns[follow]
        }
        if (active !in shown && shown.isNotEmpty()) {
            // Its row is gone, or none has been chosen yet
            active = shown.firstOrNull { it >= active.coerceAtLeast(0) } ?: shown.last()
            column = focus.columns[active]
        }
        if (active >= 0) focus.columns[active] = column
    }

    fun count(row: Int): Int =
        (homeRows.getOrNull(row) as? HomeRowLoadingState.Success)?.let {
            it.items.size + if (showViewMore && it.showViewMore && it.items.isNotEmpty()) 1 else 0
        } ?: 1

    fun moveTo(row: Int) {
        active = row
        // Only the last one of several quick presses takes the focus
        focus.arriving?.cancel()
        focus.arriving =
            scope.launch {
                // The page brings it on screen: see PageScroll
                val index = shown.indexOf(row)
                var frames = 0
                while (listState.layoutInfo.visibleItemsInfo.none { it.index == index } && frames++ < ARRIVING_FRAMES) withFrameNanos {}
                // Its card has to be there to take the focus
                val list = focus.lists[row]
                val at = focus.columns[row]
                // A row loading or in error has no list to scroll
                val cards = list?.layoutInfo?.visibleItemsInfo.orEmpty()
                if (list != null && cards.isNotEmpty() && cards.none { it.index == at }) {
                    list.scrollToItem((at - 1).coerceAtLeast(0))
                    withFrameNanos {}
                }
                // Its card may not be drawn yet
                requestFocusUntilTaken(frames = ARRIVING_FRAMES) { focus.entry(row) }
            }
    }

    val currentRows by rememberUpdatedState(homeRows)
    val currentShown by rememberUpdatedState(shown)

    fun step(way: Int): Boolean {
        val next = currentShown.getOrNull(currentShown.indexOf(active) + way) ?: return false
        column = focus.columns[next]
        moveTo(next)
        return true
    }
    // The active row goes to its height
    val scroll =
        rememberPageScroll(
            state = listState,
            target = { currentShown.indexOf(active) },
            step = ::step,
            press = { way ->
                val up = way < 0
                when {
                    step(way) -> {
                        true
                    }

                    up && hasBand -> {
                        onBand = true
                        scope.launch {
                            withFrameNanos {}
                            bandRequester.tryRequestFocus()
                        }
                        true
                    }

                    up && header != null -> {
                        headerRequester.tryRequestFocus()
                        true
                    }

                    // Nothing further down
                    else -> {
                        !up
                    }
                }
            },
        )

    // Wholphin-Personal: where the focus is given back if it is lost
    PageFocusTarget(FocusLevel.CARDS) {
        if (hasBand && onBand) bandRequester else active.takeIf { it in shown }?.let(focus::entry)
    }

    // Read before the rows change: a card which goes takes the focus with it
    val hadFocus = remember(homeRows) { Snapshot.withoutReadObservation { focus.inRows } }
    LaunchedEffect(homeRows, featuredWaiting) {
        // What had the focus is gone: the titles take it or, without any, the first row
        if (focus.waiting && !featuredWaiting && onBand) focus.started = false
        focus.waiting = featuredWaiting && hasBand
        if (hasBand && onBand) {
            if (takeFocus && !focus.started) {
                focus.started = true
                withFrameNanos {}
                bandRequester.tryRequestFocus()
            }
            return@LaunchedEffect
        }
        if (onBand) onBand = false
        if (takeFocus && !focus.started) {
            // The kept place, or the first card of the first row with something
            val waiting = homeRows.any { it is HomeRowLoadingState.Pending || it is HomeRowLoadingState.Loading }
            val content = shown.firstOrNull { (homeRows[it] as? HomeRowLoadingState.Success)?.items?.isNotEmpty() == true }
            val row = if (position.row >= 0) active else content ?: shown.firstOrNull()?.takeIf { !waiting }
            if (row != null && row in shown) {
                focus.started = true
                // Back to the page: the same card if it is still there, else the closest one
                val items = (homeRows[row] as? HomeRowLoadingState.Success)?.items
                column =
                    if (position.row < 0) {
                        0
                    } else {
                        focus.findIn(items, column)
                            ?: column.coerceIn(0, (count(row) - 1).coerceAtLeast(0))
                    }
                focus.columns[row] = column
                // The entry of the row has to be on that card before the focus is asked for
                withFrameNanos {}
                moveTo(row)
            }
        } else if (hadFocus && active in shown) {
            // Refreshed: the same card if it is still there, else the closest one
            val items = (homeRows[active] as? HomeRowLoadingState.Success)?.items
            val kept = focus.findIn(items, column)
            // The same place may now have another card, such as the next episode of the series
            val changed = kept != null && items?.getOrNull(kept)?.id?.toString() != focus.focusedId
            val target = kept ?: column.coerceIn(0, (count(active) - 1).coerceAtLeast(0))
            withFrameNanos {}
            if (target != column || changed || !focus.inRows) {
                column = target
                focus.columns[active] = target
                focus.lists[active]?.scrollToItem((target - 1).coerceAtLeast(0))
                withFrameNanos {}
                focus.entry(active).tryRequestFocus()
            }
        }
    }

    val fontScale = LocalDensity.current.fontScale
    val margin = LocalStartMargin.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        val tallest =
            homeRows
                .filterIsInstance<HomeRowLoadingState.Success>()
                .filter { it.items.isNotEmpty() }
                .maxOfOrNull { mediaRowHeight(it.viewOptions.heightDp.dp, it.viewOptions.showTitles, fontScale) }
                ?: mediaRowHeight(com.github.damontecres.wholphin.ui.Cards.height2x3, false, fontScale)
        val metrics = storyRowsMetrics(maxHeight, tallest, fontScale, places)
        // Under the featured titles the rows are lower: the first name & the top of its cards are seen
        val bandDrop = with(LocalDensity.current) { (BandRowTop - metrics.rowTop).toPx() }
        val leaveBand = {
            shown.firstOrNull()?.let {
                onBand = false
                column = focus.columns[it]
                moveTo(it)
            }
        }
        if (hasBand && featured.isEmpty()) {
            FeaturedPlace(
                requester = bandRequester,
                onUp = { if (header != null) headerRequester.tryRequestFocus() },
                onDown = { leaveBand() },
                modifier = Modifier.padding(start = margin, top = places.storyTop),
            )
        } else if (hasBand) {
            FeaturedBand(
                items = featured,
                index = bandIndex,
                onIndex = {
                    bandAt = it
                    bandItem = featured[it].id.toString()
                },
                actions = featuredActions!!,
                label = featuredLabel,
                seconds = featuredSeconds,
                showLogo = showLogo,
                rowTop = BandRowTop,
                requester = bandRequester,
                active = onBand,
                onUpdateBackdrop = onUpdateBackdrop,
                onUp = { if (header != null) headerRequester.tryRequestFocus() },
                onDown = { leaveBand() },
                modifier = Modifier.graphicsLayer { alpha = lift },
            )
        }

        if (!onBand) {
            CompositionLocalProvider(LocalPageScroll provides scroll) {
                ToldStory(
                    homeRows = homeRows,
                    active = { active },
                    column = { column },
                    room = metrics.storyRoom,
                    showLogo = showLogo,
                    onUpdateBackdrop = onUpdateBackdrop,
                    modifier =
                        Modifier
                            .graphicsLayer { alpha = 1f - lift }
                            .padding(start = margin, top = places.storyTop)
                            .height(metrics.storyRoom),
                )
            }
        }

        CompositionLocalProvider(LocalBringIntoViewSpec provides StayingSpec, LocalPageScroll provides scroll) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = metrics.rowTop, bottom = maxHeight - metrics.rowTop),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = lift * bandDrop }
                        .testTag("story_rows")
                        .onFocusChanged { focus.inRows = it.hasFocus }
                        .then(scroll.keys),
            ) {
                itemsIndexed(shown, key = { _, row -> row }) { index, row ->
                    val state = currentRows.getOrNull(row) ?: return@itemsIndexed
                    val rowList = rememberCardListState()
                    focus.lists[row] = rowList
                    StoryRow(
                        row = row,
                        state = state,
                        listState = rowList,
                        entry = focus.entry(row),
                        entryColumn = { (focus.columns[row]).coerceIn(0, (count(row) - 1).coerceAtLeast(0)) },
                        showViewMore = showViewMore,
                        showLogo = showLogo,
                        onFocus = { at, id ->
                            active = row
                            column = at
                            focus.columns[row] = at
                            focus.focusedId = id?.toString()
                            focus.focusedSeries =
                                (currentRows.getOrNull(row) as? HomeRowLoadingState.Success)
                                    ?.items
                                    ?.getOrNull(at)
                                    ?.data
                                    ?.seriesKey
                                    ?.toString()
                            onFocusPosition(RowColumn(row, at))
                        },
                        onClickItem = onClickItem,
                        onLongClickItem = onLongClickItem,
                        onClickPlay = onClickPlay,
                        onClickViewMore = onClickViewMore,
                        onRetry = onRetry,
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

        header?.let {
            Box(Modifier.padding(start = margin - SectionNamePadding, top = 12.dp)) {
                it(
                    Modifier
                        .focusProperties { down = if (onBand) bandRequester else focus.entry(active.coerceAtLeast(0)) }
                        .focusRequester(headerRequester),
                )
            }
        }

        if (featuredWaiting || loadingState == LoadingState.Pending || loadingState == LoadingState.Loading) {
            // Beside the clock
            CircularProgress(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = if (showClock) 104.dp else 24.dp)
                    .size(18.dp)
                    .testTag("home_refreshing"),
            )
        }
    }
}

/** Holds the focus where the featured titles are about to be, with nothing to choose yet */
@Composable
private fun FeaturedPlace(
    requester: FocusRequester,
    onUp: () -> Unit,
    onDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(1.dp)
            .focusRequester(requester)
            .onPreviewKeyEvent {
                val go =
                    when (it.key) {
                        Key.DirectionUp -> onUp
                        Key.DirectionDown -> onDown
                        else -> return@onPreviewKeyEvent false
                    }
                if (it.type == KeyEventType.KeyDown) go()
                true
            }.focusable()
            .testTag("featured_place"),
    )
}

/** The story & the backdrop of the focused card: only they follow every move */
@Composable
private fun ToldStory(
    homeRows: List<HomeRowLoadingState>,
    active: () -> Int,
    column: () -> Int,
    room: Dp,
    showLogo: Boolean,
    onUpdateBackdrop: (BaseItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val row = homeRows.getOrNull(active())
    val at = column()
    val focusedItem = (row as? HomeRowLoadingState.Success)?.items?.getOrNull(at)
    val currentOnUpdateBackdrop by rememberUpdatedState(onUpdateBackdrop)
    LaunchedEffect(focusedItem?.id) {
        focusedItem?.let { currentOnUpdateBackdrop(it) }
    }
    FocusedStory(row = row, column = at, room = room, showLogo = showLogo, modifier = modifier)
}
