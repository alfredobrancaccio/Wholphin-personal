package com.github.damontecres.wholphin.ui.util

/*
 * Wholphin-Personal: "No spoilers". The rule is here only: an episode not marked as seen, also if
 * started, shows its image blurred, no plot and, if asked, no name. Movies, seasons & series never
 */

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import org.jellyfin.sdk.model.api.BaseItemKind

data class Spoilers(
    val hidden: Boolean = false,
    val titlesToo: Boolean = false,
) {
    fun hides(item: BaseItem?): Boolean = hidden && item != null && item.type == BaseItemKind.EPISODE && item.data.userData?.played != true

    fun hidesTitle(item: BaseItem?): Boolean = titlesToo && hides(item)

    /** «Episode 4», the season is in what goes with it */
    fun episodeName(
        resources: Resources,
        number: Int?,
    ): String =
        number?.let { resources.getString(R.string.personal_spoiler_episode, it) }
            ?: resources.getString(R.string.personal_spoiler_episode_unnumbered)

    /**
     * [item] as it can be shown: only to draw it, never to act on it. Its image is still to be asked
     * blurred, see [hides]
     */
    fun display(
        item: BaseItem,
        resources: Resources,
    ): BaseItem =
        if (!hides(item)) {
            item
        } else {
            item.copy(
                imageUrlOverride = null,
                data =
                    item.data.copy(
                        overview = null,
                        taglines = null,
                        name = if (titlesToo) episodeName(resources, item.data.indexNumber) else item.data.name,
                    ),
            )
        }

    companion object {
        fun of(preferences: AppPreferences) =
            Spoilers(
                hidden = preferences.interfacePreferences.hideSpoilers,
                titlesToo = preferences.interfacePreferences.hideSpoilerTitles,
            )
    }
}

val LocalSpoilers = compositionLocalOf { Spoilers() }

/** See [Spoilers.display] */
@Composable
fun spoilerFree(item: BaseItem): BaseItem {
    val spoilers = LocalSpoilers.current
    val resources = LocalResources.current
    return remember(item, spoilers, resources) { spoilers.display(item, resources) }
}
