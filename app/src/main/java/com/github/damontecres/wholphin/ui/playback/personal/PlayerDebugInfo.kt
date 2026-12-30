package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the debug information with the font of the panels. Same data as upstream's PlaybackDebugOverlay:
 * when it gains rows, add them here too. See personal/docs/PLAYBACK_UI.md
 */

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.ui.formatBitrate
import com.github.damontecres.wholphin.ui.formatBytes
import com.github.damontecres.wholphin.ui.letNotEmpty
import com.github.damontecres.wholphin.ui.playback.AnalyticsState
import com.github.damontecres.wholphin.ui.playback.CurrentPlayback
import com.github.damontecres.wholphin.ui.playback.overlay.PlaybackTrackInfo
import com.github.damontecres.wholphin.ui.playback.overlay.SimpleTable
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun PlayerDebugInfo(
    analyticsState: AnalyticsState,
    currentPlayback: CurrentPlayback?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val display =
        remember(context) {
            try {
                val displayManager =
                    context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            } catch (ex: Exception) {
                Timber.e(ex)
                null
            }
        }
    val displayMode by produceState<String?>(null) {
        while (isActive) {
            value =
                display?.mode?.let {
                    val rate = String.format(Locale.getDefault(), "%.3f", it.refreshRate)
                    "${it.physicalWidth}x${it.physicalHeight}@${rate}fps, id=${it.modeId}"
                }
            delay(10.seconds)
        }
    }
    val textStyle =
        MaterialTheme.typography.bodySmall.copy(
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
            color = PlayerTheme.Content,
        )

    val memoryUsed by produceState("") {
        withContext(WholphinDispatchers.Default) {
            while (isActive) {
                val runtime = Runtime.getRuntime()
                val total = runtime.totalMemory()
                val free = runtime.freeMemory()
                val used = total - free
                val totalMemory = formatBytes(total)
                val usedMemory = formatBytes(used)
                value = "$usedMemory / $totalMemory"
                delay(2.seconds)
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            ProvideTextStyle(textStyle) {
                SimpleTable(
                    remember(currentPlayback, displayMode) {
                        buildList {
                            add("Backend:" to currentPlayback?.backend?.toString())
                            add("Play method:" to currentPlayback?.playMethod?.serialName)
                            if (currentPlayback?.backend == PlayerBackend.EXO_PLAYER) {
                                add("Video Decoder:" to currentPlayback.videoDecoder)
                                add("Audio Decoder:" to (currentPlayback.audioDecoder ?: "Non-ExoPlayer"))
                            }
                            add("Display Mode: " to displayMode)
                        }
                    },
                    modifier = Modifier.weight(1f, fill = false),
                    keyWidth = 96.dp,
                )
                SimpleTable(
                    rows =
                        listOf(
                            "Bitrate: " to analyticsState.bitrate,
                            "Bitrate (est): " to analyticsState.bitrateEstimate,
                            "Dropped frames: " to analyticsState.droppedFrames,
                            "Memory" to memoryUsed,
                        ),
                    keyWidth = 96.dp,
                    modifier = Modifier.weight(1f, fill = false),
                )
                currentPlayback?.transcodeInfo?.let { info ->
                    SimpleTable(
                        listOf(
                            "Reason:" to info.transcodeReasons.joinToString(", "),
                            "HW Accel:" to info.hardwareAccelerationType?.toString(),
                            "Container:" to info.container,
                            "Bitrate:" to info.bitrate?.let { formatBitrate(it) },
                        ),
                        modifier = Modifier.weight(1f, fill = false),
                        keyWidth = 80.dp,
                    )
                    SimpleTable(
                        listOf(
                            "Video:" to "${info.videoCodec}, ${info.width}x${info.height}",
                            "Video Direct:" to info.isVideoDirect.toString(),
                            "Audio:" to "${info.audioCodec}, ch=${info.audioChannels}",
                            "Audio Direct:" to info.isAudioDirect.toString(),
                        ),
                        modifier = Modifier.weight(1f, fill = false),
                        keyWidth = 80.dp,
                    )
                }
            }
        }
        currentPlayback?.tracks?.letNotEmpty {
            PlaybackTrackInfo(
                trackSupport = it,
                textStyle = textStyle,
            )
        }
    }
}
