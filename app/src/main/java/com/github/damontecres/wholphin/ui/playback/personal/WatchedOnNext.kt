package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: whether the video left for the next one counts as seen
 */

import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.extensions.inWholeTicks
import kotlin.time.Duration.Companion.milliseconds

/** Without credits the server knows of, the part of the video to go beyond */
private const val SEEN_AFTER = 0.75

/**
 * With credits starting in the second half of the video the first of them decides, else
 * [SEEN_AFTER]. [segments] is empty when the server's are not known
 */
fun countsAsWatched(
    positionMs: Long,
    durationMs: Long?,
    segments: List<MediaSegmentDto>,
): Boolean {
    if (durationMs == null || durationMs <= 0) return false
    val half = (durationMs / 2).milliseconds.inWholeTicks
    val credits =
        segments
            .filter { it.type == MediaSegmentType.OUTRO && it.startTicks >= half }
            .minOfOrNull { it.startTicks }
    return if (credits != null) {
        positionMs.milliseconds.inWholeTicks >= credits
    } else {
        positionMs > durationMs * SEEN_AFTER
    }
}
