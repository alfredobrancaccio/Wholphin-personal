package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: which version of a film a group plays. Versions of different length (cinema,
 * extended) cannot be kept in step, so everyone opens the main one, the source named as the item in the
 * group's queue. Not the first of the server's list: that is the one each user left halfway
 */

import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import java.util.UUID

/** Versions within this of each other are the same film, e.g. 4K & 1080p */
private const val SAME_LENGTH_TICKS = 2_000 * SyncPolicy.TICKS_PER_MS

/** The version a group plays, null when the versions can be kept in step & each one's choice stands */
fun groupSource(
    itemId: UUID,
    sources: List<MediaSourceInfo>?,
): MediaSourceInfo? {
    val lengths = sources.orEmpty().mapNotNull { it.runTimeTicks }
    if (lengths.isEmpty() || lengths.max() - lengths.min() <= SAME_LENGTH_TICKS) return null
    return sources.orEmpty().firstOrNull { it.id?.toUUIDOrNull() == itemId } ?: sources?.firstOrNull()
}

/**
 * Where a group can start from: a resume point is the one of the item itself, so it does not count for
 * another version, nor past the end of the one which opens
 */
fun groupStartMs(
    itemId: UUID,
    sources: List<MediaSourceInfo>?,
    resumeMs: Long,
): Long {
    val source = groupSource(itemId, sources) ?: return resumeMs
    val length = source.runTimeTicks?.div(SyncPolicy.TICKS_PER_MS)
    val another = source.id?.toUUIDOrNull() != itemId
    return if (another || (length != null && resumeMs >= length)) 0 else resumeMs
}
