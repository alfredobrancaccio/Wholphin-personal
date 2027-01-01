package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * Wholphin-Personal redesign: the icons a library can have in the main menu & the ones the user chose,
 * kept on the device for one server & user
 */

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.services.hilt.DefaultCoroutineScope
import com.github.damontecres.wholphin.util.WholphinDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In the order of the grid, 5 in each line. The [id] is what is saved: never change it
 */
enum class LibraryIcon(
    val id: String,
    @param:DrawableRes val drawable: Int,
    @param:StringRes val label: Int,
) {
    MOVIES("movies", R.drawable.personal_ic_movies, R.string.personal_icon_movies),
    TV("tv", R.drawable.personal_ic_tv, R.string.personal_icon_tv),
    MUSIC("music", R.drawable.personal_ic_music, R.string.personal_icon_music),
    LIVE_TV("live_tv", R.drawable.personal_ic_live_tv, R.string.personal_icon_live_tv),
    COLLECTIONS("collections", R.drawable.personal_ic_collections, R.string.personal_icon_collections),
    PLAYLISTS("playlists", R.drawable.personal_ic_playlists, R.string.personal_icon_playlists),
    VIDEO("video", R.drawable.personal_ic_video, R.string.personal_icon_video),
    STAR("star", R.drawable.personal_ic_star, R.string.personal_icon_star),
    GLOBE("globe", R.drawable.personal_ic_globe, R.string.personal_icon_globe),
    BALLOON("balloon", R.drawable.personal_ic_balloon, R.string.personal_icon_balloon),
    KITE("kite", R.drawable.personal_ic_kite, R.string.personal_icon_kite),
    SMILING_TV("smiling_tv", R.drawable.personal_ic_smiling_tv, R.string.personal_icon_smiling_tv),
    HOT_AIR_BALLOON("hot_air_balloon", R.drawable.personal_ic_hot_air_balloon, R.string.personal_icon_hot_air_balloon),
    WAND("wand", R.drawable.personal_ic_wand, R.string.personal_icon_wand),
    PENCIL("pencil", R.drawable.personal_ic_pencil, R.string.personal_icon_pencil),
    PALETTE("palette", R.drawable.personal_ic_palette, R.string.personal_icon_palette),
    KITSUNE("kitsune", R.drawable.personal_ic_kitsune, R.string.personal_icon_kitsune),
    PENCIL_TRAIL("pencil_trail", R.drawable.personal_ic_pencil_trail, R.string.personal_icon_pencil_trail),
    MASK("mask", R.drawable.personal_ic_mask, R.string.personal_icon_mask),
    CLAPPER("clapper", R.drawable.personal_ic_clapper, R.string.personal_icon_clapper),
    POPCORN("popcorn", R.drawable.personal_ic_popcorn, R.string.personal_icon_popcorn),
    GLASSES_3D("glasses_3d", R.drawable.personal_ic_glasses_3d, R.string.personal_icon_glasses_3d),
    BALL("ball", R.drawable.personal_ic_ball, R.string.personal_icon_ball),
    CAMERA("camera", R.drawable.personal_ic_camera, R.string.personal_icon_camera),
    BLOSSOM("blossom", R.drawable.personal_ic_blossom, R.string.personal_icon_blossom),
}

/** The icons chosen by hand. A library without one has the automatic icon */
internal class IconChoices(
    private val store: SharedPreferences,
) {
    private fun account(
        serverId: UUID,
        userId: UUID,
    ) = "icon/$serverId/$userId/"

    fun of(
        serverId: UUID,
        userId: UUID,
    ): Map<UUID, LibraryIcon> {
        val account = account(serverId, userId)
        return store.all.entries
            .mapNotNull { (key, value) ->
                if (!key.startsWith(account)) return@mapNotNull null
                val icon = LibraryIcon.entries.firstOrNull { it.id == value } ?: return@mapNotNull null
                val id = runCatching { UUID.fromString(key.removePrefix(account)) }.getOrNull()
                id?.let { it to icon }
            }.toMap()
    }

    /** @param icon null for the automatic one */
    fun choose(
        serverId: UUID,
        userId: UUID,
        libraryId: UUID,
        icon: LibraryIcon?,
    ) {
        val key = account(serverId, userId) + libraryId
        store.edit { if (icon == null) remove(key) else putString(key, icon.id) }
    }
}

@Singleton
class LibraryIcons
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @param:DefaultCoroutineScope private val scope: CoroutineScope,
        private val serverRepository: ServerRepository,
    ) {
        private val choices by lazy { IconChoices(menuIconsStore(context)) }
        private val _chosen = MutableStateFlow<Map<UUID, LibraryIcon>>(emptyMap())

        /** Those of the server & user in use */
        val chosen: StateFlow<Map<UUID, LibraryIcon>> = _chosen.asStateFlow()

        init {
            scope.launch(WholphinDispatchers.IO) {
                serverRepository.current
                    .map { it?.let { current -> current.server.id to current.user.id } }
                    .collect { account ->
                        _chosen.value = account?.let { choices.of(it.first, it.second) }.orEmpty()
                    }
            }
        }

        /** @param icon null for the automatic one */
        fun choose(
            libraryId: UUID,
            icon: LibraryIcon?,
        ) {
            val current = serverRepository.current.value ?: return
            choices.choose(current.server.id, current.user.id, libraryId, icon)
            _chosen.value = choices.of(current.server.id, current.user.id)
        }
    }
