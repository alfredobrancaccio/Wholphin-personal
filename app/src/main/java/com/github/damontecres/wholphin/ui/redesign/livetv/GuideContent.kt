package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: the TV guide. Data, recordings & options are those of the app's guide
 */

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.github.damontecres.wholphin.preferences.LiveTvPreferences
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogParams
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.detail.livetv.LiveTvState
import com.github.damontecres.wholphin.ui.detail.livetv.ProgramCategory
import com.github.damontecres.wholphin.ui.detail.livetv.TvChannel
import com.github.damontecres.wholphin.ui.detail.livetv.TvProgram
import com.github.damontecres.wholphin.ui.detail.livetv.hoursBetween
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.formatSeasonEpisode
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.keyShaped
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.util.ExceptionHandler
import eu.wewox.programguide.ProgramGuide
import eu.wewox.programguide.ProgramGuideDimensions
import eu.wewox.programguide.ProgramGuideItem
import eu.wewox.programguide.rememberSaveableProgramGuideState
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.abs

private val HourWidth = 240.dp
private val ChannelColumn = 190.dp
private val GuideRow = 44.dp
internal val GuideTimelineHeight = 32.dp
private val CellGap = 2.dp
private val StoryHeight = 98.dp
private val MarkRoom = 24.dp

private val Passed = Color.White.copy(alpha = .24f)
private val Left = Color.White.copy(alpha = .11f)
private val PassedFocused = Color(0xFFD6D7DB)

private val GuideDimensions =
    ProgramGuideDimensions(
        timelineHourWidth = HourWidth,
        timelineHeight = GuideTimelineHeight,
        channelWidth = ChannelColumn,
        channelHeight = GuideRow,
        // Asked by the guide: the time is drawn in the cells & among the hours, not as a line
        currentTimeWidth = 1.dp,
    )

/** The thin line at the side of a program, with "color code programs" */
private fun ProgramCategory.stripe(): Color? =
    when (this) {
        ProgramCategory.KIDS -> Color(0xFFC9A13B)
        ProgramCategory.NEWS -> Color(0xFF4A8BBE)
        ProgramCategory.MOVIE -> Color(0xFF8A68B8)
        ProgramCategory.SPORTS -> Color(0xFF479A68)
        ProgramCategory.FAKE -> null
    }

/**
 * @param onRow the row with the focus, for the header of the page
 * @param onProgram OK on a program of the guide
 * @param onNoGuide OK on a "no data" cell which is not on air
 */
@Composable
internal fun GuideContent(
    state: LiveTvState,
    preferences: LiveTvPreferences,
    now: State<LocalDateTime>,
    onRow: (Int) -> Unit,
    onFocusPosition: (RowColumn) -> Unit,
    onWatchChannel: (UUID) -> Unit,
    onProgram: (TvProgram) -> Unit,
    onNoGuide: () -> Unit,
    onFavorite: (Int, TvChannel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val channels = state.channels
    val programs = state.programs.programs
    val guideStart = state.guideTimes.firstOrNull() ?: return
    val guide = rememberSaveableProgramGuideState()
    val scope = rememberCoroutineScope()
    val mainMenu = LocalMainMenu.current
    val rows = remember(channels) { channels.withIndex().associate { it.value.id to it.index } }
    // What is drawn changes once a minute, however often the clock is read
    val minute = remember(now) { derivedStateOf { now.value.truncatedTo(ChronoUnit.MINUTES) } }
    val today by remember(now) { derivedStateOf { now.value.toLocalDate() } }
    val nowHours = remember(minute, guideStart) { derivedStateOf { hoursBetween(guideStart, minute.value) } }
    val hourStyle = LocalTextStyle.current.merge(TextStyle(fontSize = AppText.Note, lineHeight = AppText.NoteLine))
    val nowMark = rememberNowMark(guide, HourWidth, ChannelColumn, nowHours, minute, hourStyle)

    // Which program & channel: the numbers change when the guide is read again, so the time is kept too
    var programIndex by rememberSaveable { mutableIntStateOf(-1) }
    var placeChannel by rememberSaveable { mutableStateOf<String?>(null) }
    var placeTime by rememberSaveable { mutableStateOf<String?>(null) }
    var channelIndex by rememberSaveable { mutableIntStateOf(-1) }
    var focusedRow by rememberSaveable { mutableIntStateOf(0) }
    var focusedColumn by rememberSaveable { mutableIntStateOf(0) }
    var inside by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    fun indexAt(
        channel: String?,
        time: LocalDateTime,
    ): Int = programs.indexOfFirst { (channel == null || it.channelId.toString() == channel) && it.end.isAfter(time) }

    if (programIndex < 0 && programs.isNotEmpty()) {
        // On entering, what is on air on the first channel
        programIndex = indexAt(channels.firstOrNull()?.id?.toString(), now.value).coerceAtLeast(0)
    }

    val programFocus = remember { FocusRequester() }
    val channelFocus = remember { FocusRequester() }

    fun place(index: Int) {
        val program = programs.getOrNull(index) ?: return
        programIndex = index
        placeChannel = program.channelId.toString()
        placeTime = program.start.toString()
        focusedRow = rows[program.channelId] ?: 0
        focusedColumn =
            state.programs.programsByChannel[program.channelId]
                ?.indexOfFirst { it === program }
                ?.coerceAtLeast(0) ?: 0
        onRow(focusedRow)
        onFocusPosition(RowColumn(focusedRow, focusedColumn))
    }

    LaunchedEffect(programs) {
        if (programs.isEmpty()) return@LaunchedEffect
        // Read again: the same program, or what is now where it was
        val saved = placeTime?.let(LocalDateTime::parse)
        if (saved != null) {
            val again = indexAt(placeChannel, saved)
            if (again >= 0) programIndex = again
        }
        // Not taken back from the tabs or the menu
        if (entered && !inside) return@LaunchedEffect
        entered = true
        if (channelIndex < 0) {
            runCatching { guide.snapToProgram(programIndex, Alignment.Center) }
            requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { programFocus }
        } else {
            runCatching { guide.snapToChannel(channelIndex, Alignment.CenterVertically) }
            requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { channelFocus }
        }
    }

    fun goTo(row: Int) {
        val index = programs.indexOfFirst { rows[it.channelId] == row }
        if (index < 0) return
        channelIndex = -1
        place(index)
        scope.launch(ExceptionHandler()) {
            guide.animateToProgram(index, Alignment.Center)
            // The cell takes the requester at the next composition
            withFrameNanos {}
            requestFocusUntilTaken { programFocus }
        }
    }
    // As in the app: first to the start of the row, then to the first row. The last one declared comes first
    BackHandler(inside && focusedRow > 0) { goTo(0) }
    BackHandler(inside && focusedColumn > 0) { goTo(focusedRow) }

    var channelMenu by remember { mutableStateOf<Int?>(null) }
    val background = LocalPageColors.current.background

    Column(modifier.fillMaxSize().onFocusChanged { inside = it.hasFocus }.focusGroup()) {
        if (preferences.showHeader) {
            GuideStory(minute) { time ->
                if (channelIndex >= 0) {
                    state.programs.programsByChannel[channels.getOrNull(channelIndex)?.id]?.firstOrNull { it.end.isAfter(time) }
                } else {
                    programs.getOrNull(programIndex)
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            ProgramGuide(
                state = guide,
                dimensions = GuideDimensions,
                modifier = Modifier.fillMaxSize().testTag("guide"),
            ) {
                guideStartHour = 0f
                timeline(
                    count = state.guideTimes.size,
                    layoutInfo = { index ->
                        val start = state.guideTimes[index]
                        val end = state.guideTimes.getOrNull(index + 1) ?: start.plusHours(1)
                        ProgramGuideItem.Timeline(
                            startHour = hoursBetween(guideStart, start),
                            endHour = hoursBetween(guideStart, end),
                        )
                    },
                ) { index ->
                    val time = state.guideTimes[index]
                    val context = LocalContext.current
                    val day =
                        time.toLocalDate().takeIf { it != guideStart.toLocalDate() }?.let {
                            dayName(context, it, today) + " "
                        }
                    Box(Modifier.fillMaxSize().background(background), contentAlignment = Alignment.CenterStart) {
                        val text = day.orEmpty() + formatTime(context, time)
                        // The label of the time takes the place of an hour it would touch
                        if (!nowMark.covers(hoursBetween(guideStart, time), text)) {
                            Text(
                                text = text,
                                color = PlayerTheme.ContentMuted,
                                style = hourStyle,
                                maxLines = 1,
                                modifier = Modifier.padding(start = HourInset),
                            )
                        }
                    }
                }
                programs(
                    count = programs.size,
                    layoutInfo = { index ->
                        val program = programs[index]
                        // The duration accounts for the change of the clocks
                        ProgramGuideItem.Program(
                            rows[program.channelId] ?: 0,
                            program.startHours,
                            program.startHours + abs(program.endHours - program.startHours),
                        )
                    },
                ) { index ->
                    val program = programs[index]
                    ProgramCell(
                        program = program,
                        guideStart = guideStart,
                        nowHours = nowHours,
                        now = minute,
                        colorCode = preferences.colorCodePrograms,
                        onClick = {
                            if (program.isFake) {
                                if (now.value.isWithin(program.start, program.end)) {
                                    onWatchChannel(program.channelId)
                                } else {
                                    onNoGuide()
                                }
                            } else {
                                onProgram(program)
                            }
                        },
                        modifier =
                            (if (index == programIndex) Modifier.focusRequester(programFocus) else Modifier)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        channelIndex = -1
                                        place(index)
                                        scope.launch(ExceptionHandler()) { guide.animateToProgram(index, Alignment.Center) }
                                    }
                                }.testTag("program_$index"),
                    )
                }
                channels(
                    count = channels.size,
                    layoutInfo = { ProgramGuideItem.Channel(it) },
                ) { index ->
                    ChannelCell(
                        channel = channels[index],
                        onClick = { channelMenu = index },
                        modifier =
                            (if (index == channelIndex) Modifier.focusRequester(channelFocus) else Modifier)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        channelIndex = index
                                        focusedRow = index
                                        focusedColumn = 0
                                        onRow(index)
                                        onFocusPosition(RowColumn(index, 0))
                                        scope.launch(ExceptionHandler()) {
                                            guide.animateToChannel(index, Alignment.CenterVertically)
                                        }
                                    }
                                }.testTag("channel_$index"),
                    )
                }
                topCorner {
                    Box(Modifier.fillMaxSize().background(background), contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = stringResource(R.string.personal_livetv_today),
                            color = PlayerTheme.Content,
                            fontSize = AppText.Note,
                            lineHeight = AppText.NoteLine,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = PlayerTheme.ScreenPadding),
                        )
                    }
                }
            }
            NowLabel(nowMark)
            if (state.refreshing) {
                PlayerSpinner(Modifier.align(Alignment.BottomEnd).padding(24.dp))
            }
        }
    }

    channelMenu?.let { index ->
        val channel = channels.getOrNull(index) ?: return@let
        val watch = stringResource(R.string.watch_live)
        val items =
            remember(channel) {
                listOf(
                    DialogItem(watch, Icons.Default.PlayArrow, dismissOnClick = true) { onWatchChannel(channel.id) },
                    DialogItem(
                        text = if (channel.favorite) R.string.remove_favorite else R.string.add_favorite,
                        iconStringRes = R.string.fa_heart,
                        dismissOnClick = true,
                    ) { onFavorite(index, channel) },
                )
            }
        // Beside the channel, as the menus of the titles
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            DialogPopup(
                onDismissRequest = { channelMenu = null },
                params = DialogParams(false, channel.name ?: "", items),
            )
        }
    }
}

/** What the focused program is, over the guide. Of a height of its own, so the rows do not move */
@Composable
private fun GuideStory(
    minute: State<LocalDateTime>,
    programAt: (LocalDateTime) -> TvProgram?,
) {
    val now = minute.value
    val program = programAt(now)
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(StoryHeight)
                .padding(horizontal = PlayerTheme.ScreenPadding)
                .testTag("guide_story"),
    ) {
        if (program == null) return@Row
        Column(Modifier.weight(1f)) {
            Text(
                text = program.name.orEmpty(),
                color = PlayerTheme.Content,
                style = LocalTextStyle.current.merge(AppText.title(32.sp)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = programFacts(program, now),
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            program.overview?.let {
                Text(
                    text = it,
                    color = PlayerTheme.Content,
                    fontSize = AppText.Body,
                    lineHeight = AppText.NoteLine,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!program.isFake) {
            CoverImage(
                model = program.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = 160.dp, height = 90.dp),
            )
        }
    }
}

@Composable
private fun programFacts(
    program: TvProgram,
    now: LocalDateTime,
): String {
    val context = LocalContext.current
    val day = program.start.toLocalDate()
    val time =
        (if (day == now.toLocalDate()) "" else dayName(context, day, now.toLocalDate()) + " ") +
            timeRange(context, program.start, program.end)
    if (program.isFake) return time
    val episode =
        listOfNotNull(
            formatSeasonEpisode(program.seasonEpisode?.season, program.seasonEpisode?.episode),
            program.subtitle?.let { "«$it»" },
        ).joinToString(" ").ifBlank { null }
    return listOfNotNull(
        time,
        context.resources.formatDuration(program.duration.roundMinutes),
        if (now.isWithin(program.start, program.end)) timeLeft(context.resources, now, program.end) else null,
        episode,
        program.officialRating,
        if (program.isRepeat) stringResource(R.string.live_tv_repeat) else null,
    ).joinToString(DATA_SEPARATOR)
}

@Composable
private fun cellColors(rest: Float) =
    ClickableSurfaceDefaults.colors(
        containerColor = PlayerTheme.Content.copy(alpha = rest),
        contentColor = PlayerTheme.Content,
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

/** A program. On air, what has passed of it is lighter than what is left, behind its texts */
@Composable
private fun ProgramCell(
    program: TvProgram,
    guideStart: LocalDateTime,
    nowHours: State<Float>,
    now: State<LocalDateTime>,
    colorCode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onAir by remember(program) { derivedStateOf { now.value.isWithin(program.start, program.end) } }
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors =
            cellColors(
                when {
                    // Both parts of it are drawn inside
                    onAir -> 0f

                    program.isFake -> .03f

                    else -> .07f
                },
            ),
        modifier = modifier.fillMaxSize().padding(CellGap).keyShaped(),
    ) {
        val content = LocalContentColor.current
        val focused = content == PlayerTheme.FocusContent
        Box(
            Modifier.fillMaxSize().clip(PlayerTheme.RowShape).drawBehind {
                if (!onAir) return@drawBehind
                // The same point of the screen on every row
                val x =
                    (HourWidth.toPx() * (nowHours.value - program.startHours) - CellGap.toPx())
                        .coerceIn(0f, size.width)
                drawRect(if (focused) PassedFocused else Passed, size = Size(x, size.height))
                // With the focus the rest is the white of the cell
                if (!focused) drawRect(Left, topLeft = Offset(x, 0f), size = Size(size.width - x, size.height))
            },
        ) {
            val stripe = program.category?.stripe()?.takeIf { colorCode }
            if (stripe != null) {
                // Inside the curve of the cell
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                        .fillMaxHeight(.6f)
                        .width(3.dp)
                        .background(stripe, CircleShape)
                        .testTag("program_stripe"),
                )
            }
            val marked = program.isRecording || program.isSeriesRecording
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 10.dp),
            ) {
                val before = program.start.isBefore(guideStart)
                Text(
                    text = (if (before) "‹ " else "") + program.name.orEmpty(),
                    color = if (program.isFake) content.copy(alpha = .55f) else content,
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    fontWeight = if (onAir && !program.isFake) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = if (marked) MarkRoom else 0.dp),
                )
                val second =
                    listOfNotNull(
                        formatSeasonEpisode(program.seasonEpisode?.season, program.seasonEpisode?.episode),
                        program.subtitle,
                    ).joinToString(" - ")
                if (second.isNotBlank()) {
                    Text(
                        text = second,
                        color = content.copy(alpha = .7f),
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (marked) {
                RecordingMark(
                    recording = program.isRecording,
                    series = program.isSeriesRecording,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp),
                )
            }
        }
    }
}

/** One dot: it will be recorded. Two: with its series. A ring: the series is, this one is not */
@Composable
internal fun RecordingMark(
    recording: Boolean,
    series: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = LocalContentColor.current
    val dot = Modifier.size(8.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
        when {
            series && recording -> {
                Box(dot.background(color, CircleShape).testTag("mark_series"))
                Box(dot.background(color, CircleShape))
            }

            series -> {
                Box(
                    dot
                        .drawBehind {
                            val width = 1.5.dp.toPx()
                            drawCircle(color, radius = (size.minDimension - width) / 2, style = Stroke(width))
                        }.testTag("mark_ring"),
                )
            }

            recording -> {
                Box(dot.background(color, CircleShape).testTag("mark_one"))
            }
        }
    }
}

@Composable
private fun ChannelCell(
    channel: TvChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = LocalPageColors.current.background
    Box(
        Modifier
            .fillMaxSize()
            .background(background)
            .padding(start = PlayerTheme.ScreenPadding - 8.dp, end = CellGap, top = CellGap, bottom = CellGap),
    ) {
        Surface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            colors = cellColors(0f),
            modifier = modifier.fillMaxSize().keyShaped(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            ) {
                val content = LocalContentColor.current
                Text(
                    text = channel.number.orEmpty(),
                    color = content.copy(alpha = .7f),
                    fontSize = AppText.Note,
                    maxLines = 1,
                    modifier = Modifier.width(24.dp),
                )
                var logo by remember(channel.imageUrl) { mutableStateOf(channel.imageUrl != null) }
                if (logo) {
                    AsyncImage(
                        model = channel.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        onError = { logo = false },
                        modifier = Modifier.size(width = 32.dp, height = 28.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = channel.name.orEmpty(),
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (channel.favorite) {
                    Icon(
                        painter = painterResource(R.drawable.personal_ic_favorite_filled),
                        contentDescription = stringResource(R.string.favorites),
                        modifier = Modifier.size(14.dp).testTag("favorite"),
                    )
                }
            }
        }
    }
}
