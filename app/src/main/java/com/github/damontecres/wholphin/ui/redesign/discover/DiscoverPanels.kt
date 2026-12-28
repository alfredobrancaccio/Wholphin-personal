package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the request & confirmation panels of Discover, on the player's panel
 * as the ones of the libraries. They replace RequestMovieDialog & RequestSeasonsDialog: what they
 * offer & what they send is the same, keep them aligned with RequestMovie.kt and RequestSeasons.kt
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.RequestStatus
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.ui.detail.discover.MovieRequest
import com.github.damontecres.wholphin.ui.detail.discover.RequestSeason
import com.github.damontecres.wholphin.ui.detail.discover.SeerrProfile
import com.github.damontecres.wholphin.ui.detail.discover.SeerrRequestData
import com.github.damontecres.wholphin.ui.detail.discover.SeerrRootFolder
import com.github.damontecres.wholphin.ui.detail.discover.TvRequest
import com.github.damontecres.wholphin.ui.formatSeasonNumber
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.library.PanelWindow
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState

/** Beside the page, from its top. Back & left go one level up, a held press only one */
@Composable
private fun DiscoverPanel(
    title: String,
    onBack: () -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
    parent: String? = null,
    content: @Composable () -> Unit,
) = PanelWindow(
    title = title,
    top = PlayerTheme.TopPadding,
    onBack = onBack,
    onDismissRequest = onDismissRequest,
    left = left,
    parent = parent,
    content = content,
)

/** A line which holds the focus while there is nothing to choose */
@Composable
private fun PanelMessage(text: String) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = AppText.Body,
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .focusable()
                .padding(12.dp)
                .testTag("panel_message"),
    )
}

/** An action which cannot be undone is asked twice. The focus starts on keeping things as they are */
@Composable
internal fun ConfirmPanel(
    title: String,
    keep: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    DiscoverPanel(title, onDismissRequest, onDismissRequest, left) {
        PanelList(
            listOf(
                PanelRow(title = keep, testTag = "confirm_keep", onClick = onDismissRequest),
                PanelRow(title = confirm, testTag = "confirm_do", onClick = onConfirm),
            ),
        )
    }
}

@Composable
internal fun MovieRequestPanel(
    name: String,
    movieId: Int?,
    loading: LoadingState,
    data: SeerrRequestData,
    requestEnabled: Boolean,
    request4kEnabled: Boolean,
    onSubmit: (MovieRequest) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    val title = stringResource(R.string.personal_discover_request_title, name)
    if (loading != LoadingState.Success) {
        MessagePanel(title, loading, onDismissRequest, left)
        return
    }
    val noOptions =
        data.profiles.isEmpty() && data.rootFolders.isEmpty() &&
            data.profiles4k.isEmpty() && data.rootFolders4k.isEmpty()
    if (noOptions && !(requestEnabled && request4kEnabled)) {
        // Nothing to choose: the request is sent at once, as today
        MessagePanel(title, LoadingState.Loading, onDismissRequest, left)
        LaunchedEffect(Unit) { onSubmit(MovieRequest(data, movieId, request4kEnabled, null, null)) }
        return
    }
    val quality = rememberQuality(data, requestEnabled)
    RequestForm(
        title = title,
        data = data,
        quality = quality,
        canChoose4k = requestEnabled && request4kEnabled,
        seasons = emptyList(),
        canSend = true,
        onSend = { onSubmit(MovieRequest(data, movieId, quality.is4k, quality.profile?.id, quality.folder?.path)) },
        onDismissRequest = onDismissRequest,
        left = left,
    )
}

@Composable
internal fun SeriesRequestPanel(
    name: String,
    tvId: Int,
    seasons: List<RequestSeason>,
    seasons4k: List<RequestSeason>,
    loading: LoadingState,
    data: SeerrRequestData,
    requestEnabled: Boolean,
    request4kEnabled: Boolean,
    onSubmit: (TvRequest) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    val title = stringResource(R.string.personal_discover_request_title, name)
    if (loading != LoadingState.Success) {
        MessagePanel(title, loading, onDismissRequest, left)
        return
    }
    val quality = rememberQuality(data, requestEnabled)
    val shown = if (quality.is4k) seasons4k else seasons
    val requestable =
        remember(shown) {
            shown
                .filter { it.editable }
                .mapNotNull { it.season.seasonNumber }
                .toSet()
        }
    // Already there or asked for, and not to be changed
    val taken =
        remember(shown) {
            shown
                .filter { season ->
                    !season.editable &&
                        (
                            season.status == RequestStatus.PENDING ||
                                season.status == RequestStatus.APPROVED ||
                                season.status == RequestStatus.COMPLETED ||
                                season.availability == SeerrAvailability.PARTIALLY_AVAILABLE ||
                                season.availability == SeerrAvailability.AVAILABLE
                        )
                }.mapNotNull { it.season.seasonNumber }
                .toSet()
        }
    val selected =
        remember(shown) {
            mutableStateSetOf<Int>().apply {
                addAll(shown.filter { it.status == RequestStatus.PENDING }.mapNotNull { it.season.seasonNumber })
            }
        }
    val allChosen = selected.containsAll(requestable)
    val resources = LocalResources.current
    val header = stringResource(R.string.tv_seasons)
    val all =
        PanelRow(
            title = stringResource(R.string.personal_discover_all_seasons),
            checked = allChosen,
            header = header,
            testTag = "season_all",
        ) {
            if (allChosen) selected.removeAll(requestable) else selected.addAll(requestable)
        }
    val rows =
        shown.map { season ->
            val number = season.season.seasonNumber
            val checked = number in selected || number in taken
            val episodes =
                season.season.episodeCount?.let { resources.getQuantityString(R.plurals.episodes_count, it, it) }
            val status =
                statusText(
                    season.availability,
                ).takeIf { season.availability != SeerrAvailability.BLOCKLISTED }?.let { stringResource(it) }
            PanelRow(
                title = season.season.name ?: number?.let { formatSeasonNumber(it) }.orEmpty(),
                secondary = listOfNotNull(episodes, status).joinToString("  ·  ").takeIf { it.isNotEmpty() },
                checked = checked,
                enabled = season.editable,
                image = { SeasonMark(season.availability) },
                testTag = "season_$number",
            ) {
                if (checked) selected.remove(number) else number?.let { selected.add(it) }
            }
        }
    RequestForm(
        title = title,
        data = data,
        quality = quality,
        canChoose4k = requestEnabled && request4kEnabled,
        seasons = listOf(all) + rows,
        canSend = selected.isNotEmpty(),
        onSend = {
            onSubmit(TvRequest(data, tvId, selected.toList(), quality.is4k, quality.profile?.id, quality.folder?.path))
        },
        onDismissRequest = onDismissRequest,
        left = left,
    )
}

@Composable
private fun MessagePanel(
    title: String,
    loading: LoadingState,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    DiscoverPanel(title, onDismissRequest, onDismissRequest, left) {
        PanelMessage(
            if (loading is LoadingState.Error) {
                loading.message ?: stringResource(R.string.personal_filter_failed)
            } else {
                stringResource(R.string.loading)
            },
        )
    }
}

/** The signs of the cards, in the color of the row, with their place kept when there is none */
@Composable
private fun SeasonMark(availability: SeerrAvailability) {
    val icon = statusIcon(availability).takeIf { availability != SeerrAvailability.BLOCKLISTED }
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        icon?.let { Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(18.dp)) }
    }
}

/** 4K, quality profile & root folder of a request */
private class Quality(
    startIn4k: Boolean,
) {
    var is4k by mutableStateOf(startIn4k)
    var chosenProfile by mutableStateOf<Pair<Boolean, SeerrProfile>?>(null)
    var chosenFolder by mutableStateOf<Pair<Boolean, SeerrRootFolder>?>(null)
    var data = SeerrRequestData()

    val profiles get() = if (is4k) data.profiles4k else data.profiles
    val folders get() = if (is4k) data.rootFolders4k else data.rootFolders

    /** The chosen one, else the server's default. Changing quality starts from the default again */
    val profile: SeerrProfile?
        get() = chosenProfile?.takeIf { it.first == is4k }?.second ?: profiles.firstOrNull { it.default } ?: profiles.firstOrNull()
    val folder: SeerrRootFolder?
        get() = chosenFolder?.takeIf { it.first == is4k }?.second ?: folders.firstOrNull { it.default } ?: folders.firstOrNull()

    fun toggle4k() {
        is4k = !is4k
        chosenProfile = null
        chosenFolder = null
    }
}

@Composable
private fun rememberQuality(
    data: SeerrRequestData,
    requestEnabled: Boolean,
): Quality = remember { Quality(!requestEnabled) }.also { it.data = data }

private enum class Level { MAIN, PROFILE, FOLDER }

@Composable
private fun RequestForm(
    title: String,
    data: SeerrRequestData,
    quality: Quality,
    canChoose4k: Boolean,
    seasons: List<PanelRow>,
    canSend: Boolean,
    onSend: () -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    var level by remember { mutableStateOf(Level.MAIN) }
    // Where to be again when coming back from a list
    var last by remember { mutableIntStateOf(0) }
    val isDefault = stringResource(R.string.is_default)
    val profileTitle = stringResource(R.string.quality_profile)
    val folderTitle = stringResource(R.string.root_folder)
    DiscoverPanel(
        title =
            when (level) {
                Level.MAIN -> title
                Level.PROFILE -> profileTitle
                Level.FOLDER -> folderTitle
            },
        parent = stringResource(R.string.request).takeIf { level != Level.MAIN },
        onBack = { if (level == Level.MAIN) onDismissRequest() else level = Level.MAIN },
        onDismissRequest = onDismissRequest,
        left = left,
    ) {
        when (level) {
            Level.MAIN -> {
                val rows = mutableListOf<PanelRow>()
                if (canChoose4k) {
                    rows.add(
                        PanelRow(
                            title = stringResource(R.string.request_4k),
                            checked = quality.is4k,
                            testTag = "request_4k",
                            onClick = quality::toggle4k,
                        ),
                    )
                }
                quality.profile?.let {
                    val index = rows.size
                    rows.add(
                        PanelRow(
                            title = profileTitle,
                            secondary = isDefault.takeIf { _ -> it.default },
                            value = it.name,
                            submenu = true,
                            testTag = "request_profile",
                        ) {
                            last = index
                            level = Level.PROFILE
                        },
                    )
                }
                quality.folder?.let {
                    val index = rows.size
                    rows.add(
                        PanelRow(
                            title = folderTitle,
                            secondary = if (it.default) "${it.path} ($isDefault)" else it.path,
                            value = it.freeSpace,
                            submenu = true,
                            testTag = "request_folder",
                        ) {
                            last = index
                            level = Level.FOLDER
                        },
                    )
                }
                rows.addAll(seasons)
                key(Level.MAIN) {
                    Column {
                        if (rows.isNotEmpty()) {
                            PanelList(rows, Modifier.weight(1f, fill = false), initialIndex = last)
                        }
                        SendButton(canSend, onSend, focusFirst = rows.isEmpty())
                    }
                }
            }

            Level.PROFILE -> {
                key(Level.PROFILE) {
                    PanelList(
                        quality.profiles.mapIndexed { index, profile ->
                            PanelRow(
                                title = profile.name,
                                secondary = isDefault.takeIf { profile.default },
                                selected = profile == quality.profile,
                                testTag = "profile_$index",
                            ) {
                                quality.chosenProfile = quality.is4k to profile
                                level = Level.MAIN
                            }
                        },
                    )
                }
            }

            Level.FOLDER -> {
                key(Level.FOLDER) {
                    PanelList(
                        quality.folders.mapIndexed { index, folder ->
                            PanelRow(
                                title = folder.path,
                                secondary = isDefault.takeIf { folder.default },
                                value = folder.freeSpace,
                                selected = folder == quality.folder,
                                testTag = "folder_$index",
                            ) {
                                quality.chosenFolder = quality.is4k to folder
                                level = Level.MAIN
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Below the list, so it is in sight however many seasons there are */
@Composable
private fun ColumnScope.SendButton(
    enabled: Boolean,
    onClick: () -> Unit,
    focusFirst: Boolean,
) {
    val focusRequester = remember { FocusRequester() }
    if (focusFirst) LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = LongKeySurface,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
                disabledContainerColor = LongKeySurface.copy(alpha = .05f),
                disabledContentColor = PlayerTheme.Content.copy(alpha = .35f),
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            Modifier
                .padding(start = 2.dp, end = 2.dp, top = 8.dp, bottom = 2.dp)
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag("request_send"),
    ) {
        Text(
            text = stringResource(R.string.personal_discover_send),
            fontSize = AppText.Body,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 20.dp),
        )
    }
}
