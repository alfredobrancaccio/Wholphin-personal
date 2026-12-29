package com.github.damontecres.wholphin.services

/*
 * Wholphin-Personal: which track was chosen for an item, not only its number. Jellyfin renumbers the
 * tracks when an external subtitle is added (upstream issue 2029), & the saved number is then of
 * another one. Kept outside of the database, whose schema is upstream's
 */

import android.content.Context
import androidx.core.content.edit
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.RelativeMediaStream
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.util.sameLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** What tells a track from the others of its item, whatever its number */
@Serializable
data class TrackIdentity(
    /** The number it had */
    val index: Int,
    val external: Boolean,
    /** Among those of the same type, external or not */
    val position: Int,
    val language: String? = null,
    val title: String? = null,
    val codec: String? = null,
    val channels: Int? = null,
    val forced: Boolean = false,
    val hearingImpaired: Boolean = false,
    /** Of an external one, without its folder */
    val file: String? = null,
) {
    /** The same track among [streams], all of its type, or null if it is no longer there */
    fun findIn(streams: List<MediaStream>): MediaStream? {
        val pool = streams.filter { it.isExternal == external }.sortedBy { it.index }
        if (file != null) pool.firstOrNull { it.fileName == file }?.let { return it }
        val here = pool.getOrNull(position)
        val same = pool.filter { it.language == language && it.isLikeThis() }
        // The language may now be written with another code: `ita` & `it`
        val equivalent = pool.filter { it.language.sameLanguage(language) && it.isForced == forced }
        val sameButCode = equivalent.filter { it.isLikeThis() }
        return here?.takeIf { it in same }
            ?: same.firstOrNull()
            ?: pool.firstOrNull { language.isNotNullOrBlank() && it.language == language && it.isForced == forced }
            ?: here?.takeIf { it in sameButCode }
            ?: sameButCode.firstOrNull()
            ?: here?.takeIf { it in equivalent }
            ?: equivalent.firstOrNull()
    }

    /** In everything but the language */
    private fun MediaStream.isLikeThis() =
        title == this@TrackIdentity.title &&
            codec == this@TrackIdentity.codec &&
            channels == this@TrackIdentity.channels &&
            isForced == forced &&
            isHearingImpaired == hearingImpaired

    companion object {
        fun of(
            stream: MediaStream,
            streams: List<MediaStream>,
        ) = TrackIdentity(
            index = stream.index,
            external = stream.isExternal,
            position = RelativeMediaStream.getRelativeIndex(stream, streams) ?: 0,
            language = stream.language,
            title = stream.title,
            codec = stream.codec,
            channels = stream.channels,
            forced = stream.isForced,
            hearingImpaired = stream.isHearingImpaired,
            file = stream.fileName,
        )
    }
}

/**
 * What holding OK on "Subtitles" goes back to, for a movie or a series. Fields are only ever added:
 * what is saved must stay readable
 */
@Serializable
data class LastSubtitle(
    /** No longer written, saved by earlier versions */
    val onlyForced: Boolean = false,
    /** The last full ones: forced ones never take their place */
    val track: TrackIdentity? = null,
    /** The full ones were turned on over the forced ones */
    val forcedBefore: Boolean = false,
    /** Which forced ones, null if "Only forced" was the choice */
    val forcedTrack: TrackIdentity? = null,
    /** The language of the audio after it was last changed by hand */
    val changedAudio: String? = null,
    /** The full ones last in use with each language of the audio */
    val byAudio: Map<String, TrackIdentity> = emptyMap(),
)

/** What there was before the audio was first changed by hand, to go back to with its language */
@Serializable
data class SubtitlesBefore(
    val audio: String,
    val shown: SubtitlesShown,
    val onlyForced: Boolean = false,
    val track: TrackIdentity? = null,
)

private val MediaStream.fileName: String?
    get() =
        path
            ?.takeIf { isExternal }
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.takeIf { it.isNotBlank() }

/** Whether the same number means another track in [other] */
internal fun MediaSourceInfo.isNumberedAs(other: MediaSourceInfo): Boolean {
    fun MediaSourceInfo.numbers() = mediaStreams.orEmpty().map { Triple(it.index, it.type, it.isExternal) }.sortedBy { it.first }
    return numbers() == other.numbers()
}

/**
 * The number in [updated] of the track which here is [index]. As it is if it is not a track, such as
 * disabled, or null if [updated] no longer has it
 */
internal fun MediaSourceInfo.indexIn(
    updated: MediaSourceInfo,
    index: Int?,
    type: MediaStreamType,
): Int? {
    if (index == null || index < 0) return index
    val mine = mediaStreams.orEmpty().filter { it.type == type }
    val stream = mine.firstOrNull { it.index == index } ?: return index
    val theirs = updated.mediaStreams.orEmpty().filter { it.type == type }
    val identity = TrackIdentity.of(stream, mine)
    return (
        identity.findIn(theirs)
            // The file is the same one: its own tracks are still in the same order
            ?: theirs.filter { !it.isExternal && !identity.external }.sortedBy { it.index }.getOrNull(identity.position)
    )?.index
}

@Singleton
class SavedTracks
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val saved by lazy { context.getSharedPreferences("personal_saved_tracks", Context.MODE_PRIVATE) }

        private fun key(
            choice: ItemPlayback,
            type: MediaStreamType,
        ) = "${choice.userId}/${choice.itemId}/${choice.sourceId}/$type"

        private fun read(key: String): TrackIdentity? =
            try {
                saved.getString(key, null)?.takeIf { it.isNotBlank() }?.let { Json.decodeFromString<TrackIdentity>(it) }
            } catch (ex: IllegalArgumentException) {
                Timber.w(ex, "Unreadable saved track")
                null
            }

        /** [index], of the tracks [streams] of the item, was chosen */
        fun save(
            choice: ItemPlayback,
            type: MediaStreamType,
            index: Int,
            streams: List<MediaStream>,
        ) {
            val stream = streams.firstOrNull { it.type == type && it.index == index }
            saved.edit {
                if (stream == null) {
                    remove(key(choice, type))
                } else {
                    putString(key(choice, type), Json.encodeToString(TrackIdentity.of(stream, streams)))
                }
            }
        }

        /** The track of [choice] among [streams], all of [type]: null if it is no longer there */
        fun find(
            choice: ItemPlayback,
            type: MediaStreamType,
            streams: List<MediaStream>,
        ): MediaStream? {
            val index = if (type == MediaStreamType.AUDIO) choice.audioIndex else choice.subtitleIndex
            val identity = read(key(choice, type))
            if (identity != null && identity.index == index) return identity.findIn(streams)
            // Chosen before the identities were saved: the number is all there is, from now on there is more
            return streams.firstOrNull { it.index == index }?.also { save(choice, type, index, streams) }
        }

        private fun lastKey(
            userId: Int,
            titleId: UUID,
        ) = "last/$userId/$titleId"

        /** The subtitles to turn back on for [titleId], a movie or a series */
        fun lastSubtitle(
            userId: Int,
            titleId: UUID,
        ): LastSubtitle? =
            try {
                saved.getString(lastKey(userId, titleId), null)?.let { Json.decodeFromString<LastSubtitle>(it) }
            } catch (ex: IllegalArgumentException) {
                Timber.w(ex, "Unreadable last subtitle")
                null
            }

        fun saveLastSubtitle(
            userId: Int,
            titleId: UUID,
            last: LastSubtitle,
        ) = saved.edit { putString(lastKey(userId, titleId), Json.encodeToString(last)) }

        private fun beforeKey(
            userId: Int,
            titleId: UUID,
        ) = "before/$userId/$titleId"

        /** See [SubtitlesBefore], [titleId] being a movie or a series */
        fun subtitlesBefore(
            userId: Int,
            titleId: UUID,
        ): SubtitlesBefore? =
            try {
                saved.getString(beforeKey(userId, titleId), null)?.let { Json.decodeFromString<SubtitlesBefore>(it) }
            } catch (ex: IllegalArgumentException) {
                Timber.w(ex, "Unreadable subtitles to go back to")
                null
            }

        fun saveSubtitlesBefore(
            userId: Int,
            titleId: UUID,
            before: SubtitlesBefore,
        ) = saved.edit { putString(beforeKey(userId, titleId), Json.encodeToString(before)) }

        fun forgetSubtitlesBefore(
            userId: Int,
            titleId: UUID,
        ) = saved.edit { remove(beforeKey(userId, titleId)) }

        fun forget(choice: ItemPlayback) =
            saved.edit {
                remove(key(choice, MediaStreamType.AUDIO))
                remove(key(choice, MediaStreamType.SUBTITLE))
            }
    }
