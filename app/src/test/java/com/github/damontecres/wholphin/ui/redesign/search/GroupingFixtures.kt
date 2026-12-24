package com.github.damontecres.wholphin.ui.redesign.search

import com.github.damontecres.wholphin.data.model.BaseItem
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID

fun idOf(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())

fun series(name: String) = BaseItem(BaseItemDto(id = idOf(name), type = BaseItemKind.SERIES, name = name))

fun movie(name: String) = BaseItem(BaseItemDto(id = idOf(name), type = BaseItemKind.MOVIE, name = name))

/** [series] null for an episode which has none */
fun episode(
    name: String,
    series: String?,
    season: Int = 1,
    number: Int = 1,
) = BaseItem(
    BaseItemDto(
        id = idOf(name),
        type = BaseItemKind.EPISODE,
        name = name,
        seriesId = series?.let(::idOf),
        seriesName = series,
        seasonId = series?.let { idOf("$it season $season") },
        parentIndexNumber = season,
        indexNumber = number,
    ),
)
