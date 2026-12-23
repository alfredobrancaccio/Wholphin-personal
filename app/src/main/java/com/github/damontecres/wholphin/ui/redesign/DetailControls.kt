package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.CapsuleControl

/**
 * The secondary commands of a movie, for [com.github.damontecres.wholphin.ui.playback.personal.ControlsCapsule].
 * Only the available ones are listed, as in the player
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
): List<CapsuleControl> =
    buildList {
        if (resumable) {
            add(
                CapsuleControl(
                    icon = R.drawable.personal_ic_restart,
                    label = stringResource(R.string.restart),
                    testTag = "control_restart",
                    modifier = Modifier,
                    onClick = onRestart,
                ),
            )
        }
        add(
            CapsuleControl(
                icon = R.drawable.personal_ic_favorite,
                label = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
                testTag = "control_favorite",
                modifier = Modifier,
                active = favorite,
                onClick = onFavorite,
            ),
        )
        add(
            CapsuleControl(
                icon = R.drawable.personal_ic_watched,
                label = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
                testTag = "control_watched",
                modifier = Modifier,
                active = watched,
                onClick = onWatched,
            ),
        )
        if (trailerCount > 0) {
            add(
                CapsuleControl(
                    icon = R.drawable.personal_ic_trailer,
                    label = stringResource(if (trailerCount == 1) R.string.play_trailer else R.string.trailers_title),
                    testTag = "control_trailer",
                    modifier = Modifier,
                    onClick = onTrailer,
                ),
            )
        }
        if (versionCount > 1) {
            add(
                CapsuleControl(
                    icon = R.drawable.personal_ic_versions,
                    label = stringResource(R.string.version),
                    testTag = "control_version",
                    modifier = Modifier,
                    onClick = onVersion,
                ),
            )
        }
        add(
            CapsuleControl(
                icon = R.drawable.personal_ic_more,
                label = stringResource(R.string.more),
                testTag = "control_more",
                modifier = Modifier,
                onClick = onMore,
            ),
        )
    }
