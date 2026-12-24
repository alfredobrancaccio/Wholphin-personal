package com.github.damontecres.wholphin.ui.redesign.discover

import com.github.damontecres.wholphin.api.seerr.model.Genre
import com.github.damontecres.wholphin.api.seerr.model.MediaInfo
import com.github.damontecres.wholphin.api.seerr.model.MovieDetails
import com.github.damontecres.wholphin.api.seerr.model.Season
import com.github.damontecres.wholphin.api.seerr.model.TvDetails
import com.github.damontecres.wholphin.api.seerr.model.User
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.RequestStatus
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.detail.discover.RequestSeason
import com.github.damontecres.wholphin.ui.detail.discover.SeerrProfile
import com.github.damontecres.wholphin.ui.detail.discover.SeerrRequestData
import com.github.damontecres.wholphin.ui.detail.discover.SeerrRootFolder
import java.time.LocalDate

/** Sample data of the Discover pages, nothing comes from a server */
internal object DiscoverFixture {
    /** REQUEST | REQUEST_MOVIE | REQUEST_TV */
    const val CAN_REQUEST = 32 or 262144 or 524288
    const val MANAGE_BLOCKLIST = 268435456

    fun user(permissions: Int) = User(id = 1, permissions = permissions)

    val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)

    fun title(
        id: Int,
        name: String,
        type: SeerrItemType = SeerrItemType.MOVIE,
        availability: SeerrAvailability = SeerrAvailability.UNKNOWN,
        role: String? = null,
        poster: String? = null,
    ) = DiscoverItem(
        id = id,
        type = type,
        title = name,
        subtitle = role,
        overview = "Trama di $name.",
        availability = availability,
        releaseDate = LocalDate.of(2024, 3, 1),
        posterUrl = poster,
        backDropUrl = null,
        logoUrl = null,
        jellyfinItemId = null,
    )

    val people =
        listOf("Ada Riva" to "Nora", "Bruno Sala" to "Il guardiano", "Carla Neri" to "Director")
            .mapIndexed { index, (name, role) ->
                title(100 + index, name, SeerrItemType.PERSON, role = role, poster = "person/$index")
            }

    val similar =
        listOf("Il faro", "Marea alta", "L'isola", "Vento di nord", "La rotta", "Il molo", "Nebbia", "Approdo")
            .mapIndexed { index, name ->
                title(
                    200 + index,
                    name,
                    availability =
                        when (index) {
                            1 -> SeerrAvailability.AVAILABLE
                            2 -> SeerrAvailability.PENDING
                            else -> SeerrAvailability.UNKNOWN
                        },
                    poster = "poster/$index",
                )
            }

    val recommended = listOf("La tempesta", "Sale", "Orizzonte").mapIndexed { i, n -> title(300 + i, n, poster = "poster/r$i") }

    fun movie(
        status: SeerrAvailability? = null,
        name: String = "La lanterna sul mare",
        plot: String? =
            "Una guardiana di faro trova un messaggio che non doveva arrivare e decide di seguire la sua " +
                "rotta, fino a un'isola che sulle carte non esiste.",
    ) = MovieDetails(
        id = 1,
        title = name,
        overview = plot,
        releaseDate = "2024-03-01",
        runtime = 118.toBigDecimal(),
        genres = listOf(Genre(name = "Avventura"), Genre(name = "Dramma")),
        mediaInfo = status?.let { MediaInfo(status = it.status) },
    )

    fun series(
        status: SeerrAvailability? = null,
        name: String = "Le maree",
    ) = TvDetails(
        id = 2,
        name = name,
        overview = "Una famiglia di pescatori e il paese che cambia attorno a loro, una stagione dopo l'altra.",
        firstAirDate = "2023-09-14",
        episodeRunTime = listOf(48),
        genres = listOf(Genre(name = "Dramma")),
        mediaInfo = status?.let { MediaInfo(status = it.status) },
    )

    fun seasons(
        count: Int,
        available: Int = 0,
        pending: Int = 0,
    ) = (1..count).map { number ->
        val availability =
            when {
                number <= available -> SeerrAvailability.AVAILABLE
                number <= available + pending -> SeerrAvailability.PENDING
                else -> SeerrAvailability.UNKNOWN
            }
        RequestSeason(
            season = Season(seasonNumber = number, episodeCount = 8, name = "Stagione $number"),
            status = if (availability == SeerrAvailability.PENDING) RequestStatus.PENDING else RequestStatus.UNKNOWN,
            availability = availability,
            editable = availability != SeerrAvailability.AVAILABLE,
        )
    }

    val options =
        SeerrRequestData(
            serverId = 1,
            server4kId = 2,
            profiles = listOf(SeerrProfile(10, "HD 1080p", true), SeerrProfile(11, "Qualsiasi", false)),
            rootFolders =
                listOf(SeerrRootFolder(1, "/media/film", "820 GB", true), SeerrRootFolder(2, "/media/archivio", "2 TB", false)),
            profiles4k = listOf(SeerrProfile(20, "Ultra HD", true)),
            rootFolders4k = listOf(SeerrRootFolder(3, "/media/film-4k", "300 GB", true)),
        )
}
