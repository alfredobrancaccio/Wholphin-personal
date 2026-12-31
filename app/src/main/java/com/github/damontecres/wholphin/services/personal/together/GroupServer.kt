package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: adapted in part from Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999,
 * GPL-2.0, the requests of "together/TogetherPlayerSync.kt" & "together/TogetherService.kt"
 */

import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.syncPlayApi
import org.jellyfin.sdk.model.api.BufferRequestDto
import org.jellyfin.sdk.model.api.IgnoreWaitRequestDto
import org.jellyfin.sdk.model.api.NextItemRequestDto
import org.jellyfin.sdk.model.api.PlayRequestDto
import org.jellyfin.sdk.model.api.PreviousItemRequestDto
import org.jellyfin.sdk.model.api.ReadyRequestDto
import org.jellyfin.sdk.model.api.SeekRequestDto
import org.jellyfin.sdk.model.api.SetPlaylistItemRequestDto
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/** What playback asks of the group */
interface GroupServer {
    suspend fun unpause()

    suspend fun pause()

    suspend fun seek(positionMs: Long)

    suspend fun buffering(
        playlistItemId: UUID,
        positionTicks: Long,
        playing: Boolean,
        serverNow: Instant,
    )

    suspend fun ready(
        playlistItemId: UUID,
        positionTicks: Long,
        playing: Boolean,
        serverNow: Instant,
    )

    suspend fun nextItem(playlistItemId: UUID)

    suspend fun previousItem(playlistItemId: UUID)

    suspend fun selectItem(playlistItemId: UUID)

    suspend fun newQueue(
        itemIds: List<UUID>,
        positionMs: Long,
    )

    /** Whether the others go on without waiting for this TV */
    suspend fun ignoreWait(ignore: Boolean)
}

/** The server's times come as the device's local ones */
internal fun LocalDateTime.toServerInstant(): Instant = atZone(ZoneId.systemDefault()).toInstant()

private fun Instant.toRequestTime(): LocalDateTime = LocalDateTime.ofInstant(this, ZoneId.systemDefault())

class JellyfinGroupServer(
    private val api: ApiClient,
) : GroupServer {
    override suspend fun unpause() {
        api.syncPlayApi.syncPlayUnpause()
    }

    override suspend fun pause() {
        api.syncPlayApi.syncPlayPause()
    }

    override suspend fun seek(positionMs: Long) {
        api.syncPlayApi.syncPlaySeek(SeekRequestDto(positionMs * SyncPolicy.TICKS_PER_MS))
    }

    override suspend fun buffering(
        playlistItemId: UUID,
        positionTicks: Long,
        playing: Boolean,
        serverNow: Instant,
    ) {
        api.syncPlayApi.syncPlayBuffering(
            BufferRequestDto(
                `when` = serverNow.toRequestTime(),
                positionTicks = positionTicks,
                isPlaying = playing,
                playlistItemId = playlistItemId,
            ),
        )
    }

    override suspend fun ready(
        playlistItemId: UUID,
        positionTicks: Long,
        playing: Boolean,
        serverNow: Instant,
    ) {
        api.syncPlayApi.syncPlayReady(
            ReadyRequestDto(
                `when` = serverNow.toRequestTime(),
                positionTicks = positionTicks,
                isPlaying = playing,
                playlistItemId = playlistItemId,
            ),
        )
    }

    override suspend fun nextItem(playlistItemId: UUID) {
        api.syncPlayApi.syncPlayNextItem(NextItemRequestDto(playlistItemId))
    }

    override suspend fun previousItem(playlistItemId: UUID) {
        api.syncPlayApi.syncPlayPreviousItem(PreviousItemRequestDto(playlistItemId))
    }

    override suspend fun selectItem(playlistItemId: UUID) {
        api.syncPlayApi.syncPlaySetPlaylistItem(SetPlaylistItemRequestDto(playlistItemId))
    }

    override suspend fun newQueue(
        itemIds: List<UUID>,
        positionMs: Long,
    ) {
        api.syncPlayApi.syncPlaySetNewQueue(
            PlayRequestDto(
                playingQueue = itemIds,
                playingItemPosition = 0,
                startPositionTicks = positionMs * SyncPolicy.TICKS_PER_MS,
            ),
        )
    }

    override suspend fun ignoreWait(ignore: Boolean) {
        api.syncPlayApi.syncPlaySetIgnoreWait(IgnoreWaitRequestDto(ignore))
    }
}
