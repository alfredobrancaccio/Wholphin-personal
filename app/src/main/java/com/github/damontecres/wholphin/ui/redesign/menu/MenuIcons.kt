package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * Wholphin-Personal redesign: the icon beside each section of the main menu
 */

import androidx.annotation.DrawableRes
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import org.jellyfin.sdk.model.api.CollectionType
import java.util.UUID

/**
 * @param contents what the libraries are mostly made of, see [AnimationLibraries]
 * @param chosen the icons chosen by hand, which win
 */
@DrawableRes
internal fun menuIcon(
    item: NavDrawerItem,
    contents: Map<UUID, LibraryContent> = emptyMap(),
    chosen: Map<UUID, LibraryIcon> = emptyMap(),
): Int =
    when (item) {
        NavDrawerItem.Favorites -> R.drawable.personal_ic_favorite
        NavDrawerItem.Discover -> R.drawable.personal_ic_compass
        NavDrawerItem.More -> R.drawable.personal_ic_more
        is ServerNavDrawerItem -> (chosen[item.itemId] ?: automaticIcon(item.name, item.type, contents[item.itemId])).drawable
    }

/**
 * The first rule which applies: the name, which says more than what the library holds, which says more
 * than its type. Anime & documentaries are types of no server
 */
internal fun automaticIcon(
    name: String,
    type: CollectionType,
    content: LibraryContent?,
): LibraryIcon =
    when {
        name.contains("anime", ignoreCase = true) -> {
            LibraryIcon.BLOSSOM
        }

        name.contains("documentar", ignoreCase = true) -> {
            LibraryIcon.GLOBE
        }

        content == LibraryContent.ANIMATION -> {
            LibraryIcon.STAR
        }

        content == LibraryContent.ANIME -> {
            LibraryIcon.BLOSSOM
        }

        content == LibraryContent.CARTOONS -> {
            if (type == CollectionType.TVSHOWS) LibraryIcon.SMILING_TV else LibraryIcon.BALL
        }

        content == LibraryContent.FAMILY && type == CollectionType.MOVIES -> {
            LibraryIcon.HOT_AIR_BALLOON
        }

        else -> {
            when (type) {
                CollectionType.MOVIES -> LibraryIcon.MOVIES
                CollectionType.TVSHOWS -> LibraryIcon.TV
                CollectionType.MUSIC -> LibraryIcon.MUSIC
                CollectionType.LIVETV -> LibraryIcon.LIVE_TV
                CollectionType.PLAYLISTS -> LibraryIcon.PLAYLISTS
                CollectionType.HOMEVIDEOS, CollectionType.MUSICVIDEOS -> LibraryIcon.VIDEO
                else -> LibraryIcon.COLLECTIONS
            }
        }
    }
