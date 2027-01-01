package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Content of each panel. The options, values & effects are those of the previous dialogs,
 * see the mapping table in personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.formatMaxBitrate
import com.github.damontecres.wholphin.ui.playback.PlaybackDialogType
import com.github.damontecres.wholphin.ui.playback.PlaybackSettings
import com.github.damontecres.wholphin.ui.playback.SimpleMediaStream
import com.github.damontecres.wholphin.ui.playback.SubtitleDelay
import com.github.damontecres.wholphin.ui.playback.overlay.PlaybackAction
import com.github.damontecres.wholphin.ui.playback.playbackScaleOptions
import com.github.damontecres.wholphin.ui.playback.playbackSpeedOptions
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.together.LocalTogether
import com.github.damontecres.wholphin.ui.redesign.together.TogetherIcon
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.extensions.ticks
import java.text.NumberFormat
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** 0.75× with the decimal separator of the user's language */
internal fun formatSpeed(
    speed: Float,
    locale: Locale,
): String = NumberFormat.getNumberInstance(locale).format(speed.toDouble()) + "×"

private val CompactWidth = 320.dp
private val SettingsWidth = 340.dp
private val ChaptersWidth = 420.dp
private val QueueWidth = 470.dp
private val DelayWidth = 340.dp

/** Everything the panels need, the actions are the ones of the player */
data class PanelData(
    val settings: PlaybackSettings,
    val enableSubtitleDelay: Boolean,
    val enableVideoScale: Boolean,
    val chapters: List<Chapter>,
    val queue: List<PlaylistItem>,
    val currentIndex: Int,
    val player: Player,
    val sleepTimer: StateFlow<SleepTimerState> = MutableStateFlow(SleepTimerState()),
    /** Whether the sleep timer waits for the end of an episode, or of a film */
    val isEpisode: Boolean = false,
    /** A live channel: it has no end & no subtitles to search */
    val isLive: Boolean = false,
)

/**
 * @param onOpen show another panel or sub page, null closes
 */
@Composable
fun PlayerPanelContent(
    type: PlaybackDialogType,
    data: PanelData,
    onOpen: (PlaybackDialogType?) -> Unit,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onChangeSubtitleDelay: (Duration) -> Unit,
    onSeekToChapter: (Chapter) -> Unit,
    onPlayItem: (BaseItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = data.settings
    val close = { onOpen(null) }
    // Sub pages of the settings go back to them
    val backToSettings = { onOpen(PlaybackDialogType.SETTINGS) }
    when (type) {
        PlaybackDialogType.AUDIO -> {
            PlayerPanel(stringResource(R.string.audio), CompactWidth, close, modifier) {
                PanelList(
                    settings.audioStreams.map { stream ->
                        stream.toRow(settings.audioIndex) {
                            close()
                            onPlaybackActionClick(PlaybackAction.ToggleAudio(stream.index))
                        }
                    },
                )
            }
        }

        PlaybackDialogType.CAPTIONS -> {
            PlayerPanel(stringResource(R.string.subtitles), CompactWidth, close, modifier) {
                fun choose(index: Int) {
                    close()
                    onPlaybackActionClick(PlaybackAction.ToggleCaptions(index))
                }
                val rows =
                    buildList {
                        add(
                            PanelRow(
                                title = stringResource(R.string.none),
                                selected = settings.subtitleIndex == TrackIndex.DISABLED,
                                testTag = "subtitle_none",
                            ) { choose(TrackIndex.DISABLED) },
                        )
                        add(
                            PanelRow(
                                title = stringResource(R.string.only_forced_subtitles),
                                selected = settings.subtitleIndex == TrackIndex.ONLY_FORCED,
                            ) { choose(TrackIndex.ONLY_FORCED) },
                        )
                        settings.subtitleStreams.forEach { stream ->
                            add(stream.toRow(settings.subtitleIndex) { choose(stream.index) })
                        }
                        if (!data.isLive) {
                            add(
                                PanelRow(
                                    title = stringResource(R.string.search_and_download),
                                    enabled = settings.hasSubtitleDownloadPermission,
                                    submenu = true,
                                    testTag = "subtitle_search",
                                ) {
                                    close()
                                    onPlaybackActionClick(PlaybackAction.SearchCaptions)
                                },
                            )
                        }
                    }
                PanelList(rows, wrap = true)
            }
        }

        PlaybackDialogType.SETTINGS -> {
            PlayerPanel(stringResource(R.string.settings), SettingsWidth, close, modifier) {
                SettingsRoot(data, onOpen, onPlaybackActionClick)
            }
        }

        PlaybackDialogType.PLAYBACK_SPEED -> {
            val locale = LocalConfiguration.current.locales[0]
            PlayerPanel(stringResource(R.string.playback_speed), CompactWidth, backToSettings, modifier) {
                PanelList(
                    playbackSpeedOptions.map { speed ->
                        PanelRow(
                            title = formatSpeed(speed.toFloat(), locale),
                            selected = speed.toFloat() == settings.playbackSpeed,
                            testTag = "speed_$speed",
                        ) {
                            backToSettings()
                            onPlaybackActionClick(PlaybackAction.PlaybackSpeed(speed.toFloat()))
                        }
                    },
                )
            }
        }

        PlaybackDialogType.VIDEO_SCALE -> {
            PlayerPanel(stringResource(R.string.video_scale), CompactWidth, backToSettings, modifier) {
                PanelList(
                    playbackScaleOptions.map { (scale, name) ->
                        PanelRow(title = stringResource(name), selected = scale == settings.contentScale) {
                            backToSettings()
                            onPlaybackActionClick(PlaybackAction.Scale(scale))
                        }
                    },
                )
            }
        }

        PlaybackDialogType.BITRATE -> {
            PlayerPanel(stringResource(R.string.max_bitrate), CompactWidth, backToSettings, modifier) {
                PanelList(
                    AppPreference.bitrateValues.map { bitrate ->
                        PanelRow(title = formatMaxBitrate(bitrate), selected = bitrate == settings.maxBitrate) {
                            close()
                            onPlaybackActionClick(PlaybackAction.ChangeBitrate(bitrate))
                        }
                    },
                )
            }
        }

        PlaybackDialogType.SUBTITLE_DELAY -> {
            PlayerPanel(stringResource(R.string.subtitle_delay), DelayWidth, backToSettings, modifier) {
                SubtitleDelay(
                    delay = settings.subtitleDelay,
                    onChangeDelay = onChangeSubtitleDelay,
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                )
            }
        }

        PlaybackDialogType.CHAPTERS -> {
            PlayerPanel(stringResource(R.string.chapters), ChaptersWidth, close, modifier) {
                ChapterList(data, onSeekToChapter)
            }
        }

        PlaybackDialogType.QUEUE -> {
            PlayerPanel(stringResource(R.string.queue), QueueWidth, close, modifier) {
                QueueList(data, close, onPlayItem)
            }
        }

        PlaybackDialogType.SLEEP_TIMER -> {
            val sleep by data.sleepTimer.collectAsState()
            PlayerPanel(stringResource(R.string.personal_sleep_timer), CompactWidth, backToSettings, modifier) {
                val choices = SleepChoice.entries.filterNot { data.isLive && it == SleepChoice.END_OF_ITEM }
                val rows =
                    choices.map { choice ->
                        PanelRow(
                            title = sleepChoiceName(choice, data.isEpisode),
                            selected = choice == sleep.choice,
                            testTag = "sleep_${choice.name}",
                        ) {
                            backToSettings()
                            onPlaybackActionClick(PlaybackAction.SetSleepTimer(choice))
                        }
                    }
                PanelList(rows, initialIndex = choices.indexOf(sleep.choice).coerceAtLeast(0))
            }
        }

        PlaybackDialogType.TOGETHER -> {
            val together = LocalTogether.current
            val state = together?.state?.collectAsState()?.value
            val group = state?.group
            if (together != null && group != null) {
                PlayerPanel(group.name, CompactWidth, close, modifier) {
                    val me = together.userName
                    val person: @Composable () -> Unit = { TogetherIcon(R.drawable.personal_ic_person) }
                    val names =
                        group.members.map {
                            PanelRow(
                                title = if (it == me) stringResource(R.string.personal_together_you, it) else it,
                                image = person,
                            ) {}
                        }
                    val leave =
                        PanelRow(
                            title = stringResource(R.string.personal_together_leave),
                            secondary = stringResource(R.string.personal_together_leave_note),
                            image = { TogetherIcon(R.drawable.personal_ic_exit) },
                            testTag = "together_leave",
                        ) {
                            close()
                            together.leave()
                        }
                    PanelList(names + leave, initialIndex = names.size)
                }
            } else {
                LaunchedEffect(Unit) { close() }
            }
        }

        PlaybackDialogType.DEBUG -> {
            Unit
        }
    }
}

private fun SimpleMediaStream.toRow(
    current: Int?,
    onClick: () -> Unit,
) = PanelRow(
    title = language ?: streamTitle ?: displayTitle,
    secondary =
        if (details == null) {
            displayTitle.takeIf { streamTitle != null || language != null }
        } else {
            listOfNotNull(streamTitle.takeIf { language != null }, details).joinToString(" · ")
        },
    selected = index == current,
    testTag = "track_$index",
    onClick = onClick,
)

@Composable
private fun sleepChoiceName(
    choice: SleepChoice,
    isEpisode: Boolean,
): String =
    when (choice) {
        SleepChoice.OFF -> {
            stringResource(R.string.personal_sleep_off)
        }

        SleepChoice.END_OF_ITEM -> {
            stringResource(if (isEpisode) R.string.personal_sleep_end_episode else R.string.personal_sleep_end_movie)
        }

        else -> {
            stringResource(R.string.personal_sleep_minutes, choice.minutes ?: 0)
        }
    }

@Composable
private fun SettingsRoot(
    data: PanelData,
    onOpen: (PlaybackDialogType?) -> Unit,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
) {
    val settings = data.settings
    val locale = LocalConfiguration.current.locales[0]
    val sleep by data.sleepTimer.collectAsState()
    val rows =
        buildList {
            add(
                PanelRow(
                    title = stringResource(R.string.playback_speed),
                    value = formatSpeed(settings.playbackSpeed, locale),
                    submenu = true,
                    enabled = settings.playbackSpeedEnabled,
                    testTag = "setting_speed",
                ) { onOpen(PlaybackDialogType.PLAYBACK_SPEED) },
            )
            if (data.enableVideoScale) {
                add(
                    PanelRow(
                        title = stringResource(R.string.video_scale),
                        value = playbackScaleOptions[settings.contentScale]?.let { stringResource(it) },
                        submenu = true,
                        testTag = "setting_scale",
                    ) { onOpen(PlaybackDialogType.VIDEO_SCALE) },
                )
            }
            if (data.enableSubtitleDelay) {
                add(
                    PanelRow(
                        title = stringResource(R.string.subtitle_delay),
                        value = settings.subtitleDelay.toString(),
                        submenu = true,
                        testTag = "setting_delay",
                    ) { onOpen(PlaybackDialogType.SUBTITLE_DELAY) },
                )
            }
            add(
                PanelRow(
                    title = stringResource(R.string.max_bitrate),
                    value = formatMaxBitrate(settings.maxBitrate),
                    submenu = true,
                    testTag = "setting_bitrate",
                ) { onOpen(PlaybackDialogType.BITRATE) },
            )
            add(
                PanelRow(
                    title = stringResource(R.string.personal_sleep_timer),
                    value = sleep.secondsShown?.let { sleepTimeLeft(it) } ?: sleepChoiceName(sleep.choice, data.isEpisode),
                    submenu = true,
                    testTag = "setting_sleep",
                ) { onOpen(PlaybackDialogType.SLEEP_TIMER) },
            )
            add(
                PanelRow(
                    title =
                        stringResource(if (settings.showDebugInfo) R.string.hide_debug_info else R.string.show_debug_info),
                    checked = settings.showDebugInfo,
                    testTag = "setting_debug",
                ) {
                    onOpen(null)
                    onPlaybackActionClick(PlaybackAction.ShowDebug)
                },
            )
        }
    PanelList(rows, initialIndex = rows.indexOfFirst { it.enabled })
}

@Composable
private fun Thumbnail(
    url: String?,
    width: Dp,
    height: Dp,
    fallback: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .width(width)
                .height(height)
                .background(LocalContentColor.current.copy(alpha = .12f), PlayerTheme.ImageShape),
    ) {
        Text(text = fallback, fontSize = AppText.Note, lineHeight = AppText.NoteLine)
        if (url != null) {
            CoverImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(width).height(height),
            )
        }
    }
}

@Composable
private fun ChapterList(
    data: PanelData,
    onSeekToChapter: (Chapter) -> Unit,
) {
    val imageUrlService = LocalImageUrlService.current

    fun chapterAt(position: Long) = data.chapters.indexOfLast { it.position.inWholeMilliseconds <= position }.coerceAtLeast(0)
    val initial = remember(data.chapters) { chapterAt(data.player.currentPosition) }
    // Follows playback: only a change of chapter recomposes the list
    val current by produceState(initial, data.chapters, data.player) {
        while (true) {
            value = chapterAt(data.player.currentPosition)
            delay(PROGRESS_POLL_MS)
        }
    }
    val rows =
        data.chapters.mapIndexed { index, chapter ->
            val number = stringResource(R.string.player_chapter_value, index + 1)
            val time = formatTimecode(chapter.position.inWholeMilliseconds)
            val url =
                chapter.tag?.let {
                    imageUrlService.getItemImageUrl(
                        itemId = chapter.itemId,
                        imageType = ImageType.CHAPTER,
                        tag = it,
                        imageIndex = chapter.index,
                        fillHeight = 120,
                    )
                }
            PanelRow(
                title = chapter.name ?: number,
                secondary = listOfNotNull(number.takeIf { chapter.name != null }, time).joinToString(" · "),
                selected = index == current,
                testTag = "chapter_$index",
                image = { Thumbnail(url, 96.dp, 54.dp, "${index + 1}") },
            ) { onSeekToChapter(chapter) }
        }
    PanelList(rows, initialIndex = initial)
}

private const val PROGRESS_POLL_MS = 500L

private fun currentFraction(player: Player): Float {
    val duration = player.duration
    return if (duration > 0) player.currentPosition.toFloat() / duration else 0f
}

@Composable
private fun QueueList(
    data: PanelData,
    close: () -> Unit,
    onPlayItem: (BaseItem) -> Unit,
) {
    val resources = LocalResources.current
    val imageUrlService = LocalImageUrlService.current
    // The whole queue, including what was already played; intros only while playing
    val entries =
        remember(data.queue, data.currentIndex) {
            data.queue.withIndex().filter { it.value !is PlaylistItem.Intro || it.index == data.currentIndex }
        }
    // Read only while drawing the bar of the current item, so nothing else is recomposed
    val playedFraction =
        produceState(currentFraction(data.player), data.player, data.currentIndex) {
            while (true) {
                value = currentFraction(data.player)
                delay(PROGRESS_POLL_MS)
            }
        }
    var season: Int? = null
    // Wholphin-Personal
    val spoilers = LocalSpoilers.current
    val rows =
        entries.map { (index, entry) ->
            val item = entry.item
            val shownName = if (spoilers.hidesTitle(item)) spoilers.episodeName(resources, item.data.indexNumber) else item.name
            val playing = index == data.currentIndex
            val episode = item.type == BaseItemKind.EPISODE
            val header =
                if (episode && item.data.parentIndexNumber != season) {
                    season = item.data.parentIndexNumber
                    listOfNotNull(item.data.seriesName, item.data.seasonName).joinToString(" · ").ifBlank { null }
                } else {
                    null
                }
            val title =
                if (episode) {
                    if (spoilers.hidesTitle(item)) {
                        shownName.orEmpty()
                    } else {
                        listOfNotNull(item.data.indexNumber?.let { "E$it" }, item.name).joinToString(" · ")
                    }
                } else {
                    shownName ?: ""
                }
            val runtime = item.data.runTimeTicks?.ticks
            val status =
                when {
                    playing -> resources.getString(R.string.player_now_playing)
                    item.played -> resources.getString(R.string.player_watched)
                    else -> null
                }
            val secondary =
                listOfNotNull(
                    item.data.productionYear
                        ?.takeIf { !episode }
                        ?.toString(),
                    runtime?.inWholeMinutes?.minutes?.toString(),
                    status,
                ).joinToString(" · ")
            val progress: (() -> Float)? =
                if (playing) {
                    { playedFraction.value }
                } else {
                    item.data.userData
                        ?.playedPercentage
                        ?.takeIf { it > 0 }
                        ?.let { percentage -> { (percentage / 100).toFloat() } }
                }
            val url =
                if (spoilers.hides(item)) {
                    remember(item) { imageUrlService.getItemImageUrl(item, ImageType.PRIMARY, blur = true) }
                } else {
                    imageUrlService.rememberImageUrl(item)
                }
            val wide = episode || (item.aspectRatio ?: 1f) > 1f
            PanelRow(
                title = title,
                secondary = secondary,
                header = header,
                selected = playing,
                progress = progress,
                testTag = "queue_$index",
                image = {
                    Thumbnail(url, if (wide) 112.dp else 42.dp, 63.dp, "")
                },
            ) {
                close()
                if (!playing) onPlayItem(item)
            }
        }
    PanelList(rows)
}
