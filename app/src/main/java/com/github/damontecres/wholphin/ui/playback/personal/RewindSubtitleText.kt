package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the subtitles of a rewind which the player does not have: a file beside the
 * video, or any track of a converted one. Their text is read from the server & drawn over the video
 */

import androidx.annotation.OptIn
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.text.webvtt.WebvttParser
import com.github.damontecres.wholphin.services.isForcedOrSigns
import com.github.damontecres.wholphin.services.isSigns
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.sameLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import org.jellyfin.sdk.model.api.MediaStream
import timber.log.Timber
import java.util.UUID

/** [wanted] if it is text, else a full track of text in the same language, if there is one */
fun textSubtitlesFor(
    wanted: MediaStream,
    streams: List<MediaStream>,
): MediaStream? =
    wanted.takeIf { it.isTextSubtitleStream }
        ?: wanted.language?.let { language ->
            streams.firstOrNull {
                it.isTextSubtitleStream && !isForcedOrSigns(it) && !isSigns(it) && it.language.sameLanguage(language)
            }
        }

@OptIn(UnstableApi::class)
fun parseSubtitleText(vtt: String): List<CuesWithTiming> {
    val bytes = vtt.toByteArray()
    val result = mutableListOf<CuesWithTiming>()
    WebvttParser().parse(bytes, 0, bytes.size, SubtitleParser.OutputOptions.allCues()) { result.add(it) }
    return result
}

@OptIn(UnstableApi::class)
fun List<CuesWithTiming>.cuesAt(positionMs: Long): List<Cue> {
    val at = positionMs * 1000
    return filter { at >= it.startTimeUs && at < it.startTimeUs + it.durationUs }.flatMap { it.cues }
}

/**
 * The texts read for the title playing, each asked for once: one which failed is not asked again
 * until another title has been played
 */
@OptIn(UnstableApi::class)
class SubtitleTextStore(
    private val scope: CoroutineScope,
    private val load: suspend (itemId: UUID, sourceId: String, index: Int) -> String,
) {
    private var title: UUID? = null
    private val texts = mutableMapOf<Pair<String, Int>, Deferred<List<CuesWithTiming>?>>()

    @Synchronized
    fun forTitle(itemId: UUID) {
        if (title == itemId) return
        title = itemId
        texts.values.forEach { it.cancel() }
        texts.clear()
    }

    /** Null when it could not be read */
    @Synchronized
    fun get(
        itemId: UUID,
        sourceId: String,
        index: Int,
    ): Deferred<List<CuesWithTiming>?> {
        forTitle(itemId)
        return texts.getOrPut(sourceId to index) {
            scope.async(WholphinDispatchers.IO) {
                try {
                    parseSubtitleText(load(itemId, sourceId, index)).takeIf { it.isNotEmpty() }
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Timber.w(ex, "Cannot read the subtitle %s of %s", index, itemId)
                    null
                }
            }
        }
    }
}

/** Fills in the time between two positions of a player which only reports whole seconds */
class SmoothPosition(
    private val coarse: Boolean,
) {
    private var reported = -1L
    private var since = 0L

    fun at(
        positionMs: Long,
        nowMs: Long,
        playing: Boolean,
        speed: Float,
    ): Long {
        if (!coarse) return positionMs
        if (positionMs != reported || !playing) {
            reported = positionMs
            since = nowMs
        }
        return positionMs + ((nowMs - since) * speed).toLong().coerceIn(0L, 999L)
    }
}
