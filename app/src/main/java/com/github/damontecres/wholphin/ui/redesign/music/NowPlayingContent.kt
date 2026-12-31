package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Wholphin-Personal redesign: "Now playing" without its data source: the cover & the song in the
 * middle, the keys of the player, the queue & the options in panels, the lyrics & the visualizer at
 * the sides. See NowPlayingScreen.kt
 */

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.AudioItem
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.components.QueueContextActions
import com.github.damontecres.wholphin.ui.components.buildContextForMusicQueue
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayButton
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.NamedKey
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.keyShaped
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.LocalClock
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.LyricLine
import kotlin.time.Duration.Companion.milliseconds

/** What "Now playing" shows */
data class NowPlayingUi(
    val current: AudioItem? = null,
    /** Read one by one, the queue can be long */
    val queue: List<AudioItem> = emptyList(),
    val queueVersion: Long = 0,
    val currentIndex: Int = 0,
    /** Null without lyrics */
    val lyrics: List<LyricLine>? = null,
    val currentLyric: Int? = null,
    val showCover: Boolean = true,
    val showVisualizer: Boolean = false,
    val showBackdrop: Boolean = true,
    val showLyrics: Boolean = true,
    val showClock: Boolean = true,
    val playing: Boolean = true,
    val shuffle: Boolean = false,
    /** 0 off, 1 one song, 2 the whole queue, as the player counts */
    val repeatMode: Int = 0,
    val previousEnabled: Boolean = true,
    val nextEnabled: Boolean = true,
    val durationMs: Long = 0,
    val loading: Boolean = false,
)

enum class NowPlayingOption { COVER, VISUALIZER, BACKDROP, LYRICS }

class NowPlayingActions(
    val onPlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onBack10: () -> Unit = {},
    val onForward30: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onPlayIndex: (Int) -> Unit = {},
    val onMove: (Int, Boolean) -> Unit = { _, _ -> },
    val queue: QueueContextActions = QueueContextActions({}, { _, _ -> }, { _, _ -> }, onClickRemoveFromQueue = { _, _ -> }),
    val onOption: (NowPlayingOption, Boolean) -> Unit = { _, _ -> },
    val onSeek: (LyricLine) -> Unit = {},
)

/** The controls of the player: they go away by themselves */
interface NowPlayingControls {
    val visible: Boolean

    fun show()

    fun hide()

    fun pulse()

    /** Nothing goes away while a panel is open */
    fun keep(open: Boolean)

    /** What the keys do while the controls are hidden: those of the player */
    fun onHiddenKey(event: KeyEvent): Boolean
}

private class Focus {
    val page = FocusRequester()
    val play = FocusRequester()
    val queueKey = FocusRequester()
    val optionsKey = FocusRequester()
    val lyrics = FocusRequester()
}

private const val PANEL_NONE = 0
private const val PANEL_QUEUE = 1
private const val PANEL_OPTIONS = 2

@Composable
fun NowPlayingContent(
    ui: NowPlayingUi,
    actions: NowPlayingActions,
    controls: NowPlayingControls,
    position: () -> Long,
    viz: () -> IntArray,
    modifier: Modifier = Modifier,
    startPanel: Int = PANEL_NONE,
    backdrop: @Composable () -> Unit = {},
) {
    val focus = remember { Focus() }
    var panel by rememberSaveable { mutableIntStateOf(startPanel) }
    var closed by remember { mutableIntStateOf(PANEL_NONE) }
    var lyricsFocused by remember { mutableLongStateOf(0L) }
    var inLyrics by remember { mutableStateOf(false) }
    val hasLyrics = ui.showLyrics && !ui.lyrics.isNullOrEmpty() && panel != PANEL_QUEUE
    val visible = controls.visible || panel != PANEL_NONE

    LaunchedEffect(panel) { controls.keep(panel != PANEL_NONE) }
    LaunchedEffect(Unit) { controls.show() }
    LaunchedEffect(visible, panel) {
        if (panel != PANEL_NONE) return@LaunchedEffect
        val from = closed
        closed = PANEL_NONE
        if (visible) {
            requestFocusUntilTaken {
                when (from) {
                    PANEL_QUEUE -> focus.queueKey
                    PANEL_OPTIONS -> focus.optionsKey
                    else -> focus.play
                }
            }
        } else if (!inLyrics) {
            requestFocusUntilTaken { focus.page }
        }
    }
    // As in the app: the lyrics are left after a while without moving in them
    LaunchedEffect(lyricsFocused) {
        if (lyricsFocused > 0) {
            controls.hide()
            delay(5_000.milliseconds)
            inLyrics = false
            if (!controls.visible) focus.page.tryRequestFocus()
        }
    }
    BackHandler(visible && panel == PANEL_NONE && !inLyrics) { controls.hide() }
    BackHandler(inLyrics) {
        inLyrics = false
        lyricsFocused = 0
        focus.page.tryRequestFocus()
    }

    fun close() {
        closed = panel
        panel = PANEL_NONE
        controls.show()
    }

    Box(
        modifier
            .fillMaxSize()
            .background(PlayerTheme.FocusContent)
            .onPreviewKeyEvent {
                if (controls.visible) controls.pulse()
                false
            }.testTag("now_playing"),
    ) {
        if (ui.showBackdrop) backdrop()
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = .62f))
                .background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Color.Black.copy(alpha = .8f))),
        )
        // Holds the focus while there is nothing else to hold it
        Box(
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent {
                    if (controls.visible) {
                        false
                    } else if (hasLyrics && it.key == Key.DirectionUp && it.type == KeyEventType.KeyUp) {
                        focus.lyrics.tryRequestFocus()
                        true
                    } else {
                        controls.onHiddenKey(it)
                    }
                }.focusRequester(focus.page)
                .focusable(),
        )
        if (ui.showClock) {
            Text(
                text = LocalClock.current.timeString.value,
                color = PlayerTheme.Content,
                fontSize = AppText.Body,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 24.dp),
            )
        }
        val queueOpen = panel == PANEL_QUEUE
        Song(
            ui = ui,
            modifier =
                if (queueOpen) {
                    Modifier.align(Alignment.TopStart).padding(start = 48.dp, top = 44.dp).width(364.dp)
                } else {
                    Modifier.align(Alignment.TopCenter).padding(top = 44.dp).width(520.dp)
                },
        )
        if (ui.showVisualizer && !queueOpen) {
            Visualizer(viz, Modifier.align(Alignment.TopStart).padding(start = 48.dp, top = 120.dp).size(182.dp, 160.dp))
        }
        if (hasLyrics) {
            Lyrics(
                lines = ui.lyrics.orEmpty(),
                current = ui.currentLyric,
                focused = inLyrics,
                onSeek = actions.onSeek,
                onFocused = {
                    inLyrics = true
                    lyricsFocused++
                },
                requester = focus.lyrics,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 80.dp).size(236.dp, 200.dp),
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 46.dp)) {
                if (!queueOpen) Progress(position, ui.durationMs, Modifier.padding(horizontal = 48.dp))
                Keys(
                    ui = ui,
                    actions = actions,
                    focus = focus,
                    panel = panel,
                    onPanel = { if (panel == it) close() else panel = it },
                    onUp = {
                        if (hasLyrics) focus.lyrics.tryRequestFocus()
                    },
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }
        if (queueOpen) {
            QueuePanel(
                ui = ui,
                actions = actions,
                onBack = ::close,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 30.dp),
            )
        }
        if (panel == PANEL_OPTIONS) {
            OptionsPanel(
                ui = ui,
                onOption = actions.onOption,
                onBack = ::close,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 146.dp),
            )
        }
    }
}

@Composable
private fun Song(
    ui: NowPlayingUi,
    modifier: Modifier,
) {
    val current = ui.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(Modifier.size(236.dp), contentAlignment = Alignment.Center) {
            if (ui.showCover) {
                AsyncImage(
                    model = current?.imageUrl,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(PlayerTheme.ImageShape)
                            .background(LocalPageColors.current.emptyImage)
                            .testTag("now_playing_cover"),
                )
            }
        }
        Text(
            text = current?.title ?: if (ui.queue.isEmpty()) stringResource(R.string.personal_music_no_songs) else "",
            color = PlayerTheme.Content,
            style = LocalTextStyle.current.merge(AppText.title(30.sp)),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = listOfNotNull(current?.artistNames, current?.albumTitle).filter { it.isNotBlank() }.joinToString(" · "),
            color = PlayerTheme.ContentMuted,
            fontSize = AppText.Body,
            lineHeight = AppText.BodyLine,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Where the song is: it cannot be moved, as in the app */
@Composable
private fun Progress(
    position: () -> Long,
    durationMs: Long,
    modifier: Modifier,
) {
    val at = position()
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(4.dp)) {
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = .25f), cornerRadius = radius)
            val done = if (durationMs > 0) (at.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            drawRoundRect(Color.White, size = Size(size.width * done, size.height), cornerRadius = radius)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(trackTime(at.milliseconds), color = PlayerTheme.ContentMuted, fontSize = AppText.Note)
            Text(trackTime(durationMs.milliseconds), color = PlayerTheme.ContentMuted, fontSize = AppText.Note)
        }
    }
}

/** Play is in the middle of the screen: the two groups at its sides are as wide as each other */
@Composable
private fun Keys(
    ui: NowPlayingUi,
    actions: NowPlayingActions,
    focus: Focus,
    panel: Int,
    onPanel: (Int) -> Unit,
    onUp: () -> Unit,
    modifier: Modifier,
) {
    val anyOpen = panel != PANEL_NONE
    val shuffle =
        ActionKey(
            R.drawable.personal_ic_shuffle,
            stringResource(if (ui.shuffle) R.string.personal_music_shuffle_on else R.string.personal_key_shuffle),
            "shuffle",
            active = ui.shuffle,
            onClick = actions.onShuffle,
        )
    val repeat =
        ActionKey(
            if (ui.repeatMode == 1) R.drawable.personal_ic_repeat_one else R.drawable.personal_ic_repeat,
            stringResource(
                when (ui.repeatMode) {
                    1 -> R.string.personal_music_repeat_one
                    2 -> R.string.personal_music_repeat_all
                    else -> R.string.personal_music_repeat
                },
            ),
            "repeat",
            active = ui.repeatMode != 0,
            onClick = actions.onRepeat,
        )
    val previous =
        ActionKey(
            R.drawable.personal_ic_previous,
            stringResource(R.string.personal_music_previous),
            "previous",
            onClick = { if (ui.previousEnabled) actions.onPrevious() },
        )
    val back =
        ActionKey(R.drawable.baseline_fast_rewind_24, stringResource(R.string.personal_music_back), "back", onClick = actions.onBack10)
    val forward =
        ActionKey(
            R.drawable.baseline_fast_forward_24,
            stringResource(R.string.personal_music_forward),
            "forward",
            onClick = actions.onForward30,
        )
    val next =
        ActionKey(
            R.drawable.personal_ic_next,
            stringResource(R.string.personal_music_next),
            "next",
            onClick = { if (ui.nextEnabled) actions.onNext() },
        )
    val queue =
        ActionKey(
            R.drawable.personal_ic_queue,
            stringResource(R.string.personal_music_queue),
            "queue",
            modifier = Modifier.focusRequester(focus.queueKey),
            open = panel == PANEL_QUEUE,
            onClick = { onPanel(PANEL_QUEUE) },
        )
    val options =
        ActionKey(
            R.drawable.personal_ic_settings,
            stringResource(R.string.personal_music_options),
            "options",
            modifier = Modifier.focusRequester(focus.optionsKey),
            open = panel == PANEL_OPTIONS,
            onClick = { onPanel(PANEL_OPTIONS) },
        )
    val stop = ActionKey(R.drawable.personal_ic_stop, stringResource(R.string.personal_music_stop), "stop", onClick = actions.onStop)

    @Composable
    fun key(
        action: ActionKey,
        usable: Boolean = true,
    ) = NamedKey(
        action,
        PlayerKeyHeight,
        modifier = Modifier.testTag(action.testTag),
        dimmed = (anyOpen && !action.open) || !usable,
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .onPreviewKeyEvent {
                    val up = it.key == Key.DirectionUp
                    val down = it.key == Key.DirectionDown
                    if (up || down) {
                        if (it.type == KeyEventType.KeyUp) {
                            if (down) onPanel(PANEL_QUEUE) else onUp()
                        }
                        true
                    } else {
                        false
                    }
                },
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
            key(shuffle)
            key(repeat)
            key(previous, ui.previousEnabled)
            key(back)
        }
        PlayButton(
            showPlay = !ui.playing,
            onClick = actions.onPlayPause,
            modifier =
                Modifier
                    .focusRequester(focus.play)
                    .alpha(if (anyOpen) .45f else 1f)
                    .testTag("now_playing_play"),
        )
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start)) {
            key(forward)
            key(next, ui.nextEnabled)
            key(queue)
            key(options)
            key(stop)
        }
    }
}

/** Bars following the sound, drawn without measuring anything again */
@Composable
private fun Visualizer(
    data: () -> IntArray,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val values = data()
        val bars = 17
        val width = 6.dp.toPx()
        val step = (size.width - width) / (bars - 1)
        repeat(bars) { index ->
            val value = if (values.isEmpty()) 0 else values[index * values.size / bars]
            val height = (size.height * value / 256f).coerceIn(width / 2, size.height)
            drawRoundRect(
                color = Color.White.copy(alpha = .7f),
                topLeft = Offset(index * step, size.height - height),
                size = Size(width, height),
                cornerRadius = CornerRadius(width / 2),
            )
        }
    }
}

@Composable
private fun Lyrics(
    lines: List<LyricLine>,
    current: Int?,
    focused: Boolean,
    onSeek: (LyricLine) -> Unit,
    onFocused: () -> Unit,
    requester: FocusRequester,
    modifier: Modifier,
) {
    val state = rememberLazyListState(((current ?: 0) - 2).coerceAtLeast(0))
    val entry = remember { FocusRequester() }
    val entryIndex = (current ?: 0).coerceIn(0, lines.lastIndex)
    LaunchedEffect(current, focused) {
        if (!focused && current != null) state.animateScrollToItem((current - 2).coerceAtLeast(0))
    }
    LazyColumn(
        state = state,
        modifier =
            modifier
                .focusRequester(requester)
                .focusProperties { onEnter = { entry.tryRequestFocus() } }
                .testTag("lyrics"),
    ) {
        itemsIndexed(lines) { index, line ->
            val now = index == current
            Surface(
                onClick = { onSeek(line) },
                shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
                colors =
                    rowColors(
                        if (now || current == null) PlayerTheme.Content else PlayerTheme.Content.copy(alpha = .45f),
                    ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) onFocused() }
                        .then(if (index == entryIndex) Modifier.focusRequester(entry) else Modifier),
            ) {
                Text(
                    text = line.text.ifBlank { " " },
                    fontSize = if (now) AppText.Heading else AppText.Body,
                    lineHeight = if (now) AppText.Heading * 1.25f else AppText.BodyLine,
                    fontWeight = if (now) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun OptionsPanel(
    ui: NowPlayingUi,
    onOption: (NowPlayingOption, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    fun row(
        option: NowPlayingOption,
        title: String,
        on: Boolean,
    ) = PanelRow(title = title, checked = on, testTag = "option_${option.name}", onClick = { onOption(option, !on) })

    val rows =
        listOf(
            row(NowPlayingOption.COVER, stringResource(R.string.show_album_cover), ui.showCover),
            row(NowPlayingOption.VISUALIZER, stringResource(R.string.show_visualizer), ui.showVisualizer),
            row(NowPlayingOption.BACKDROP, stringResource(R.string.show_backdrop), ui.showBackdrop),
            row(NowPlayingOption.LYRICS, stringResource(R.string.show_lyrics), ui.showLyrics),
        )
    PlayerPanel(
        title = stringResource(R.string.personal_music_options),
        width = 340.dp,
        onBack = onBack,
        modifier = modifier,
    ) {
        PanelList(rows)
    }
}

/** The permission the visualizer needs, explained before the system asks it again */
@Composable
internal fun VisualizerRationale(
    onCancel: () -> Unit,
    onContinue: () -> Unit,
) = ConfirmPanel(
    title = stringResource(R.string.show_visualizer),
    body = stringResource(R.string.visualizer_rationale),
    onCancel = onCancel,
    onConfirm = onContinue,
    confirmLabel = stringResource(R.string.continue_string),
)

@Composable
private fun QueuePanel(
    ui: NowPlayingUi,
    actions: NowPlayingActions,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val resources = LocalResources.current
    val count = ui.queue.size
    val start = ui.currentIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
    val state = rememberLazyListState((start - 2).coerceAtLeast(0))
    val entry = remember { FocusRequester() }
    val entryKey = remember { if (count > 0) ui.queue[start].key else null }
    var menu by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    LaunchedEffect(Unit) { requestFocusUntilTaken { entry } }
    PlayerPanel(
        title =
            stringResource(R.string.personal_music_queue) + " · " +
                pluralStringResource(R.plurals.personal_music_songs, count, count),
        width = 470.dp,
        onBack = onBack,
        modifier = modifier,
    ) {
        LazyColumn(state = state, modifier = Modifier.fillMaxWidth().heightIn(max = 308.dp).testTag("queue_list")) {
            // The version makes the rows read again what moved
            items(count, key = { ui.queue[it].key }, contentType = { ui.queueVersion > -1 }) { index ->
                val song = ui.queue[index]
                QueueRow(
                    number = index + 1,
                    song = song,
                    playing = index == ui.currentIndex,
                    onClick = { actions.onPlayIndex(index) },
                    onLongClick = { menu = index to true },
                    onUp = { if (index > 0) actions.onMove(index, true) },
                    onDown = { if (index < count - 1) actions.onMove(index, false) },
                    onMore = { menu = index to false },
                    modifier = if (song.key == entryKey) Modifier.focusRequester(entry) else Modifier,
                    tag = "queue_$index",
                )
            }
        }
    }
    menu?.let { (index, held) ->
        if (index < count) {
            val song = ui.queue[index]
            CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
                DialogPopup(
                    showDialog = true,
                    title = song.title.orEmpty(),
                    dialogItems = remember(song, index) { buildContextForMusicQueue(resources, song, index, actions.queue) },
                    onDismissRequest = { menu = null },
                    dismissOnClick = true,
                    waitToLoad = held,
                )
            }
        }
    }
}

private class QueueFocus {
    var card by mutableStateOf(false)
    var keys by mutableStateOf(false)
}

/** A song of the queue: with the focus it also has the keys which move it & open its menu */
@Composable
private fun QueueRow(
    number: Int,
    song: AudioItem,
    playing: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier,
    tag: String,
) {
    val focus = remember { QueueFocus() }
    val card = remember { FocusRequester() }
    val first = remember { FocusRequester() }
    val lit = focus.card || focus.keys
    Box(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .onFocusChanged { if (!it.hasFocus) focus.keys = false },
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors =
                if (focus.keys) {
                    ClickableSurfaceDefaults.colors(
                        containerColor = PlayerTheme.FocusContainer,
                        contentColor = PlayerTheme.FocusContent,
                    )
                } else {
                    rowColors()
                },
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            modifier =
                Modifier
                    .fillMaxSize()
                    .keyShaped()
                    .focusRequester(card)
                    .onFocusChanged { focus.card = it.isFocused }
                    .onKeyEvent {
                        if (it.key == Key.DirectionRight && it.type == KeyEventType.KeyDown) {
                            first.tryRequestFocus()
                            true
                        } else {
                            false
                        }
                    }.testTag(tag),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                Text(
                    text = "$number",
                    color = LocalContentColor.current.copy(alpha = .65f),
                    fontSize = AppText.Note,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 20.dp),
                )
                Box(Modifier.padding(horizontal = 8.dp).size(18.dp)) {
                    if (playing) {
                        Icon(
                            painter = painterResource(R.drawable.personal_ic_now_playing),
                            contentDescription = stringResource(R.string.now_playing),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title.orEmpty(),
                        fontSize = AppText.Body,
                        lineHeight = AppText.Body * 1.2f,
                        fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artistNames.orEmpty(),
                        color = LocalContentColor.current.copy(alpha = .65f),
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = song.runtime?.let { trackTime(it) }.orEmpty(),
                    color = LocalContentColor.current.copy(alpha = .7f),
                    fontSize = AppText.Note,
                    // The keys take its end while the row has the focus
                    modifier = Modifier.padding(start = 12.dp, end = if (lit) 108.dp else 4.dp),
                )
            }
        }
        if (lit) {
            Row(
                // Over the focused row, which the system draws above its neighbours
                Modifier.align(Alignment.CenterEnd).zIndex(1f).padding(end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val keys =
                    listOf(
                        Triple(R.drawable.personal_ic_move_up, R.string.personal_move_up, onUp),
                        Triple(R.drawable.personal_ic_move_down, R.string.personal_move_down, onDown),
                        Triple(R.drawable.personal_ic_more, R.string.more, onMore),
                    )
                keys.forEachIndexed { index, (icon, label, onKey) ->
                    Surface(
                        onClick = onKey,
                        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
                        colors =
                            ClickableSurfaceDefaults.colors(
                                containerColor = Color.Transparent,
                                contentColor = PlayerTheme.FocusContent,
                                focusedContainerColor = PlayerTheme.FocusContent,
                                focusedContentColor = PlayerTheme.Content,
                            ),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                        modifier =
                            Modifier
                                .size(32.dp)
                                .keyShaped()
                                .then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                                .onFocusChanged { if (it.isFocused) focus.keys = true }
                                .onKeyEvent {
                                    if (index == 0 && it.key == Key.DirectionLeft && it.type == KeyEventType.KeyDown) {
                                        focus.keys = false
                                        card.tryRequestFocus()
                                        true
                                    } else {
                                        false
                                    }
                                }.testTag("${tag}_key$index"),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(painterResource(icon), stringResource(label), Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
