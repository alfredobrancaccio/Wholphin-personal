package com.github.damontecres.wholphin.ui.playback

import androidx.compose.ui.layout.ContentScale
import kotlin.time.Duration

/**
 * What can be open during playback, shown by the panels in `ui/playback/personal`
 */
enum class PlaybackDialogType {
    DEBUG,
    CAPTIONS,
    SETTINGS,
    AUDIO,
    PLAYBACK_SPEED,
    VIDEO_SCALE,
    SUBTITLE_DELAY,
    BITRATE,
    CHAPTERS,
    QUEUE,

    /** Wholphin-Personal */
    SLEEP_TIMER,

    /** Wholphin-Personal: who is in the group */
    TOGETHER,
}

data class PlaybackSettings(
    val showDebugInfo: Boolean,
    val audioIndex: Int?,
    val audioStreams: List<SimpleMediaStream>,
    val subtitleIndex: Int?,
    val subtitleStreams: List<SimpleMediaStream>,
    val playbackSpeed: Float,
    val contentScale: ContentScale,
    val subtitleDelay: Duration,
    val hasSubtitleDownloadPermission: Boolean,
    val playbackSpeedEnabled: Boolean,
    val maxBitrate: Long,
)
