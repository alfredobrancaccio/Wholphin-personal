package com.github.damontecres.wholphin.ui.playback.personal

import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind

/**
 * Whether [next] is the episode right after [finished], of the same series: the one which follows in the season,
 * counting double episodes, or the first of the season after
 *
 * Specials and missing numbers never count
 */
fun followsEpisode(
    finished: BaseItemDto?,
    next: BaseItemDto,
): Boolean {
    if (finished?.type != BaseItemKind.EPISODE || next.type != BaseItemKind.EPISODE) return false
    if (finished.seriesId == null || finished.seriesId != next.seriesId) return false
    val season = finished.parentIndexNumber ?: return false
    val nextSeason = next.parentIndexNumber ?: return false
    val last = finished.indexNumberEnd ?: finished.indexNumber ?: return false
    val number = next.indexNumber ?: return false
    if (season < 1) return false
    return (nextSeason == season && number == last + 1) || (nextSeason == season + 1 && number == 1)
}
