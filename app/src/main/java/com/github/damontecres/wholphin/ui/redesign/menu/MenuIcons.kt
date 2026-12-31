package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * Wholphin-Personal redesign: the icon beside each section of the main menu
 */

import androidx.annotation.DrawableRes
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import org.jellyfin.sdk.model.api.CollectionType

/** A library's name says more than its type: anime & documentaries are types of no server */
@DrawableRes
internal fun menuIcon(item: NavDrawerItem): Int =
    when (item) {
        NavDrawerItem.Favorites -> R.drawable.personal_ic_favorite
        NavDrawerItem.Discover -> R.drawable.personal_ic_discover
        NavDrawerItem.More -> R.drawable.personal_ic_more
        is ServerNavDrawerItem -> libraryIcon(item.name, item.type)
    }

@DrawableRes
private fun libraryIcon(
    name: String,
    type: CollectionType,
): Int =
    when {
        name.contains("anime", ignoreCase = true) -> {
            R.drawable.personal_ic_star
        }

        name.contains("documentar", ignoreCase = true) -> {
            R.drawable.personal_ic_globe
        }

        else -> {
            when (type) {
                CollectionType.MOVIES -> R.drawable.personal_ic_movies
                CollectionType.TVSHOWS -> R.drawable.personal_ic_tv
                CollectionType.MUSIC -> R.drawable.personal_ic_music
                CollectionType.LIVETV -> R.drawable.personal_ic_live_tv
                CollectionType.PLAYLISTS -> R.drawable.personal_ic_playlists
                CollectionType.HOMEVIDEOS, CollectionType.MUSICVIDEOS -> R.drawable.personal_ic_video
                else -> R.drawable.personal_ic_collections
            }
        }
    }
