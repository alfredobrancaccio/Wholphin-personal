package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: "Watch together", Jellyfin's SyncPlay. A group on the server whose members (this TV,
 * a browser, a phone) play the same item in step. The server decides: members ask, it answers everyone
 *
 * Adapted in part from Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999, GPL-2.0,
 * "together/TogetherModels.kt"
 */

import org.jellyfin.sdk.model.api.SendCommandType
import org.jellyfin.sdk.model.api.SyncPlayUserAccessType
import java.time.Instant
import java.util.UUID

/** What the user may do, as the server says */
enum class TogetherAccess {
    NONE,
    JOIN,
    CREATE,
    ;

    companion object {
        fun of(type: SyncPlayUserAccessType?) =
            when (type) {
                SyncPlayUserAccessType.CREATE_AND_JOIN_GROUPS -> CREATE
                SyncPlayUserAccessType.JOIN_GROUPS -> JOIN
                SyncPlayUserAccessType.NONE, null -> NONE
            }
    }
}

/** A group, as listed & as joined. [members] are user names: never logged */
data class TogetherGroup(
    val id: UUID,
    val name: String,
    val members: List<String>,
    val playing: Boolean = false,
)

/** The group's queue, only what the TV needs */
data class GroupQueue(
    val itemIds: List<UUID>,
    val playlistItemIds: List<UUID>,
    val index: Int,
    val startPositionTicks: Long,
) {
    val itemId: UUID? get() = itemIds.getOrNull(index)
    val playlistItemId: UUID? get() = playlistItemIds.getOrNull(index)
}

/** An order of the server, at [whenAt] on its clock */
data class GroupCommand(
    val type: SendCommandType,
    val playlistItemId: UUID,
    val positionMs: Long,
    val whenAt: Instant,
)

/** The connection with the group. [LOST] is after a while of [RETRYING], & asks what to do */
enum class GroupLink {
    OK,
    RETRYING,
    LOST,
}

data class TogetherState(
    val group: TogetherGroup? = null,
    /** The name of the group being joined or created */
    val joining: String? = null,
    val link: GroupLink = GroupLink.OK,
    /** The group waits for somebody to be ready */
    val waiting: Boolean = false,
    /** The player page is there */
    val inPlayer: Boolean = false,
) {
    val active: Boolean get() = group != null || joining != null
}

enum class TogetherFailure {
    CREATE,
    JOIN,
    LIBRARY,
}

/** Short things said over the video */
sealed interface TogetherNotice {
    data object Paused : TogetherNotice

    data class Seek(
        val positionMs: Long,
        val forward: Boolean,
    ) : TogetherNotice

    data class Joined(
        val name: String,
    ) : TogetherNotice

    data class Left(
        val name: String,
    ) : TogetherNotice

    data object LinkLost : TogetherNotice

    /** The group does not exist any more */
    data object Gone : TogetherNotice

    data class Failed(
        val failure: TogetherFailure,
    ) : TogetherNotice
}
