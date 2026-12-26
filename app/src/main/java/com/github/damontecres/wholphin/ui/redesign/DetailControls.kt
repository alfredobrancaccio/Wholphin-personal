package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.damontecres.wholphin.R

/**
 * The secondary commands of a movie, for [NamedKeys]. Only the available ones are listed
 */
@Composable
fun detailControls(
    resumable: Boolean,
    favorite: Boolean,
    watched: Boolean,
    trailerCount: Int,
    versionCount: Int,
    onRestart: () -> Unit,
    onFavorite: () -> Unit,
    onWatched: () -> Unit,
    onTrailer: () -> Unit,
    onVersion: () -> Unit,
    onMore: () -> Unit,
): List<ActionKey> =
    buildList {
        if (resumable) {
            add(
                ActionKey(
                    icon = R.drawable.personal_ic_restart,
                    label = stringResource(R.string.personal_key_restart),
                    testTag = "control_restart",
                    onClick = onRestart,
                ),
            )
        }
        add(
            ActionKey(
                icon = R.drawable.personal_ic_favorite,
                label = stringResource(R.string.personal_key_favorite),
                description = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
                testTag = "control_favorite",
                active = favorite,
                activeIcon = R.drawable.personal_ic_favorite_filled,
                onClick = onFavorite,
            ),
        )
        add(
            ActionKey(
                icon = R.drawable.personal_ic_watched,
                label = stringResource(R.string.player_watched),
                description = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
                testTag = "control_watched",
                active = watched,
                activeIcon = R.drawable.personal_ic_watched_filled,
                onClick = onWatched,
            ),
        )
        if (trailerCount > 0) {
            add(
                ActionKey(
                    icon = R.drawable.personal_ic_trailer,
                    label = stringResource(R.string.personal_key_trailer),
                    testTag = "control_trailer",
                    onClick = onTrailer,
                ),
            )
        }
        if (versionCount > 1) {
            add(
                ActionKey(
                    icon = R.drawable.personal_ic_versions,
                    label = stringResource(R.string.personal_key_versions),
                    testTag = "control_version",
                    onClick = onVersion,
                ),
            )
        }
        add(
            ActionKey(
                icon = R.drawable.personal_ic_more,
                label = stringResource(R.string.more),
                testTag = "control_more",
                onClick = onMore,
            ),
        )
    }
