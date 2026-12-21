package com.github.damontecres.wholphin.ui.playback

import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.extensions.inWholeTicks
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * How close to the end of the content an [MediaSegmentType.OUTRO] segment must end to be considered terminal
 *
 * Segment providers & containers are not perfectly accurate, so an exact match with the duration is not required.
 */
internal val TERMINAL_OUTRO_TOLERANCE: Duration = 5.seconds

/**
 * Converts a player duration in milliseconds to a [Duration], or null if it is unknown/invalid
 *
 * Media3 reports an unknown duration as `C.TIME_UNSET`, which is negative
 */
internal fun playerDurationOrNull(durationMs: Long): Duration? = if (durationMs > 0) durationMs.milliseconds else null

/**
 * Finds the Outro segment that runs until the end of the content, if any
 *
 * An Outro is terminal if it ends no more than [tolerance] before the end of the content.
 * Outros which end earlier (eg followed by a post-credits scene) are never terminal.
 *
 * This is deliberately conservative. It returns `null` when:
 * - [duration] is unknown, zero, or negative
 * - there are no usable Outro segments
 *
 * Segments are ignored if they are for another item, have a negative start, do not end after they start,
 * start at or after the end of the content, or end more than [tolerance] after the end of the content.
 * The input does not need to be sorted, and segments may overlap. If several are terminal, the one
 * starting last is chosen so that Next Up is never shown earlier than the data supports.
 */
internal fun findTerminalOutro(
    segments: List<MediaSegmentDto>,
    itemId: UUID,
    duration: Duration?,
    tolerance: Duration = TERMINAL_OUTRO_TOLERANCE,
): MediaSegmentDto? {
    if (duration == null || !duration.isFinite() || duration <= Duration.ZERO) return null
    val durationTicks = duration.inWholeTicks
    val toleranceTicks = tolerance.inWholeTicks
    return segments
        .filter {
            it.type == MediaSegmentType.OUTRO &&
                it.itemId == itemId &&
                it.startTicks >= 0 &&
                it.endTicks > it.startTicks &&
                it.startTicks < durationTicks &&
                it.endTicks <= durationTicks + toleranceTicks &&
                it.endTicks >= durationTicks - toleranceTicks
        }.maxByOrNull { it.startTicks }
}
