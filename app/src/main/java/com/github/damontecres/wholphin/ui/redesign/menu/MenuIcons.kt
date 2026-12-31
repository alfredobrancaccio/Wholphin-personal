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
 * A library's name says more than what it holds, which says more than its type: anime &
 * documentaries are types of no server
 *
 * @param animation the libraries made mostly of animation, see [AnimationLibraries]
 */
@DrawableRes
internal fun menuIcon(
    item: NavDrawerItem,
    animation: Set<UUID> = emptySet(),
): Int =
    when (item) {
        NavDrawerItem.Favorites -> R.drawable.personal_ic_favorite
        NavDrawerItem.Discover -> R.drawable.personal_ic_compass
        NavDrawerItem.More -> R.drawable.personal_ic_more
        is ServerNavDrawerItem -> libraryIcon(item.name, item.type, item.itemId in animation)
    }

@DrawableRes
private fun libraryIcon(
    name: String,
    type: CollectionType,
    mostlyAnimation: Boolean,
): Int =
    when {
        name.contains("anime", ignoreCase = true) -> {
            R.drawable.personal_ic_star
        }

        name.contains("documentar", ignoreCase = true) -> {
            R.drawable.personal_ic_globe
        }

        mostlyAnimation -> {
            R.drawable.personal_ic_star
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
