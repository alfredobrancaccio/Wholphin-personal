package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the data & dialogs of the new Discover movie & series pages. They mirror
 * DiscoverMovieDetails() and DiscoverSeriesDetails(), which stay the pages used while "New interface"
 * is off: check them when upstream changes those functions or their headers
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.api.seerr.model.MovieDetails
import com.github.damontecres.wholphin.api.seerr.model.TvDetails
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrPermission
import com.github.damontecres.wholphin.data.model.canRequestMovies
import com.github.damontecres.wholphin.data.model.canRequestTv
import com.github.damontecres.wholphin.data.model.hasPermission
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.TrailerService
import com.github.damontecres.wholphin.services.jellyfinId
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverMovieViewModel
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverSeriesViewModel
import com.github.damontecres.wholphin.ui.formatDate
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.listToDotString
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.logoSize
import com.github.damontecres.wholphin.ui.redesign.sizedImageUrl
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

private const val SLOW_MS = 8_000L

@Composable
fun DiscoverMovieScreen(
    preferences: UserPreferences,
    destination: Destination.DiscoveredItem,
    modifier: Modifier = Modifier,
    viewModel: DiscoverMovieViewModel =
        hiltViewModel<DiscoverMovieViewModel, DiscoverMovieViewModel.Factory>(
            creationCallback = { it.create(destination.item) },
        ),
) {
    LifecycleResumeEffect(Unit) {
        viewModel.init()
        onPauseOrDispose { }
    }
    val state by viewModel.state.collectAsState()
    val userConfig by viewModel.userConfig.collectAsState(null)
    val requestEnabled by viewModel.requestEnabled.collectAsState(false)
    val request4kEnabled by viewModel.request4kEnabled.collectAsState(false)

    when (val loading = state.movie) {
        is DataLoadingState.Error -> {
            ErrorMessage(loading, modifier.focusable())
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            DiscoverLoading(modifier)
        }

        is DataLoadingState.Success<MovieDetails> -> {
            val movie = loading.data
            val context = LocalContext.current
            val resources = LocalResources.current
            val unknown = stringResource(R.string.unknown)
            val directors =
                remember(movie) {
                    movie.credits
                        ?.crew
                        ?.filter { it.job == "Director" && it.name.isNotNullOrBlank() }
                        ?.joinToString(", ") { it.name!! }
                        ?.takeIf { it.isNotBlank() }
                }
            val directedBy = directors?.let { stringResource(R.string.directed_by, it) }
            val rating = state.rating
            val details =
                remember(movie, rating, resources) {
                    val release =
                        movie.releases?.results?.let { results ->
                            results.firstOrNull { it.iso31661 == Locale.getDefault().country }
                                ?: results.firstOrNull { it.iso31661 == Locale.US.country }
                                ?: results.firstOrNull()
                        }
                    listToDotString(
                        listOfNotNull(
                            movie.releaseDate?.takeIf { it.isNotBlank() }?.let(::localDate),
                            movie.runtime
                                ?.toDouble()
                                ?.minutes
                                ?.roundMinutes
                                ?.let { resources.formatDuration(it) },
                            release
                                ?.releaseDates
                                ?.firstOrNull()
                                ?.certification
                                ?.takeIf { it.isNotNullOrBlank() },
                        ),
                        rating?.audienceRating,
                        rating?.criticRating?.toFloat(),
                    )
                }
            var overview by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
            val detail =
                DiscoverDetail(
                    title = movie.title ?: unknown,
                    series = false,
                    availability = SeerrAvailability.from(movie.mediaInfo?.status) ?: SeerrAvailability.UNKNOWN,
                    canRequest = userConfig.canRequestMovies,
                    canCancel = state.canCancelRequest,
                    canManageBlocklist = userConfig.hasPermission(SeerrPermission.MANAGE_BLOCKLIST),
                    logoUrl = rememberLogo(movie.mediaInfo?.jellyfinId),
                    tagline = movie.tagline,
                    plot = movie.overview,
                    credits = credits(movie.genres?.mapNotNull { it.name }, directedBy),
                    details = details,
                    trailers = state.trailers,
                    people = state.people,
                    similar = state.similar,
                    recommended = state.recommended,
                )
            val actions =
                DiscoverActions(
                    onRequest = viewModel::requestOnClick,
                    onGoTo = { viewModel.goTo(movie.mediaInfo, BaseItemKind.MOVIE) },
                    onCancel = { movie.id?.let { viewModel.cancelRequest(it) } },
                    onToggleBlocklist = viewModel::toggleBlocklist,
                    onTrailer = {
                        TrailerService.onClick(
                            context,
                            it,
                            viewModel::navigateTo,
                            preferences.appPreferences.interfacePreferences.trailerApp,
                        )
                    },
                    onShowOverview = {
                        overview =
                            ItemDetailsDialogInfo(
                                title = movie.title ?: unknown,
                                overview = movie.overview,
                                genres = movie.genres?.mapNotNull { it.name }.orEmpty(),
                                files = listOf(),
                            )
                    },
                    onClickItem = { viewModel.navigateTo(Destination.DiscoveredItem(it)) },
                )
            DiscoverDetailContent(
                detail = detail,
                showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                actions = actions,
                modifier = modifier,
                requestPanel = { sent, dismiss, left ->
                    MovieRequestPanel(
                        name = detail.title,
                        movieId = movie.id,
                        loading = state.profileLoading,
                        data = state.requestData,
                        requestEnabled = requestEnabled,
                        request4kEnabled = request4kEnabled,
                        onSubmit = {
                            viewModel.request(it)
                            sent()
                        },
                        onDismissRequest = dismiss,
                        left = left,
                    )
                },
            )
            overview?.let {
                ItemDetailsDialog(info = it, showFilePath = false, onDismissRequest = { overview = null })
            }
        }
    }
}

@Composable
fun DiscoverSeriesScreen(
    preferences: UserPreferences,
    destination: Destination.DiscoveredItem,
    modifier: Modifier = Modifier,
    viewModel: DiscoverSeriesViewModel =
        hiltViewModel<DiscoverSeriesViewModel, DiscoverSeriesViewModel.Factory>(
            creationCallback = { it.create(destination.item) },
        ),
) {
    val state by viewModel.state.collectAsState()
    val userConfig by viewModel.userConfig.collectAsState(null)
    val requestEnabled by viewModel.requestEnabled.collectAsState()
    val request4kEnabled by viewModel.request4kEnabled.collectAsState()

    when (val loading = state.tvSeries) {
        is DataLoadingState.Error -> {
            ErrorMessage(loading, modifier.focusable())
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            DiscoverLoading(modifier)
        }

        is DataLoadingState.Success<TvDetails> -> {
            val series = loading.data
            val context = LocalContext.current
            val resources = LocalResources.current
            val unknown = stringResource(R.string.unknown)
            val rating = state.rating
            val details =
                remember(series, rating, resources) {
                    listToDotString(
                        listOfNotNull(
                            series.firstAirDate?.takeIf { it.isNotBlank() }?.let(::localDate),
                            series.episodeRunTime
                                ?.average()
                                ?.takeIf { !it.isNaN() && it > 0 }
                                ?.minutes
                                ?.roundMinutes
                                ?.let { resources.formatDuration(it) },
                        ),
                        rating?.audienceRating,
                        rating?.criticRating?.toFloat(),
                    )
                }
            var overview by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
            // The view model works out the state after the title arrives: until then the title's own one
            val availability =
                state.availability.takeIf { it != SeerrAvailability.UNKNOWN }
                    ?: SeerrAvailability.from(series.mediaInfo?.status)
                    ?: SeerrAvailability.UNKNOWN
            val detail =
                DiscoverDetail(
                    title = series.name ?: unknown,
                    series = true,
                    availability = availability,
                    canRequest = userConfig.canRequestTv,
                    canCancel = state.canCancelRequest,
                    canManageBlocklist = userConfig.hasPermission(SeerrPermission.MANAGE_BLOCKLIST),
                    logoUrl = rememberLogo(series.mediaInfo?.jellyfinId),
                    plot = series.overview,
                    credits = credits(series.genres?.mapNotNull { it.name }, null),
                    details = details,
                    trailers = state.trailers,
                    people = state.people,
                    similar = state.similar,
                    recommended = state.recommended,
                )
            val actions =
                DiscoverActions(
                    onRequest = viewModel::requestOnClick,
                    onGoTo = { viewModel.goTo(series.mediaInfo, BaseItemKind.SERIES) },
                    onCancel = { series.id?.let { viewModel.cancelRequest(it) } },
                    onToggleBlocklist = viewModel::toggleBlocklist,
                    onTrailer = {
                        TrailerService.onClick(
                            context,
                            it,
                            viewModel::navigateTo,
                            preferences.appPreferences.interfacePreferences.trailerApp,
                        )
                    },
                    onShowOverview = {
                        overview =
                            ItemDetailsDialogInfo(
                                title = series.name ?: unknown,
                                overview = series.overview,
                                genres = series.genres?.mapNotNull { it.name }.orEmpty(),
                                files = listOf(),
                            )
                    },
                    onClickItem = { viewModel.navigateTo(Destination.DiscoveredItem(it)) },
                )
            DiscoverDetailContent(
                detail = detail,
                showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                actions = actions,
                modifier = modifier,
                requestPanel = { sent, dismiss, left ->
                    SeriesRequestPanel(
                        name = detail.title,
                        tvId = series.id ?: -1,
                        seasons = state.seasons,
                        seasons4k = state.seasons4k,
                        loading = state.profileLoading,
                        data = state.requestData,
                        requestEnabled = requestEnabled,
                        request4kEnabled = request4kEnabled,
                        onSubmit = {
                            sent()
                            viewModel.request(it)
                        },
                        onDismissRequest = dismiss,
                        left = left,
                    )
                },
            )
            overview?.let {
                ItemDetailsDialog(info = it, showFilePath = false, onDismissRequest = { overview = null })
            }
        }
    }
}

/** Genres & director on one line, nothing for what is missing */
private fun credits(
    genres: List<String>?,
    directedBy: String?,
): String? =
    listOfNotNull(genres?.takeIf { it.isNotEmpty() }?.joinToString(", "), directedBy)
        .joinToString("  ·  ")
        .takeIf { it.isNotEmpty() }

/** Seerr's "2024-03-01" in the user's language. What cannot be read stays as it is */
internal fun localDate(date: String): String = runCatching { formatDate(LocalDate.parse(date)) }.getOrDefault(date)

/** A logo exists only for a title which is in the library, asked at the size it is shown */
@Composable
private fun rememberLogo(jellyfinId: UUID?): String? {
    val imageUrlService = LocalImageUrlService.current
    val density = LocalDensity.current
    return remember(jellyfinId, density) {
        jellyfinId?.let {
            sizedImageUrl(imageUrlService.getItemImageUrl(it, ImageType.LOGO), logoSize(density).height)
        }
    }
}

/**
 * Waiting for Seerr. It holds the focus, and after a while says why it is taking long: Back always
 * works
 */
@Composable
internal fun DiscoverLoading(modifier: Modifier = Modifier) {
    val focusRequester = remember { FocusRequester() }
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        focusRequester.tryRequestFocus()
        delay(SLOW_MS)
        slow = true
    }
    Box(
        modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .testTag("discover_loading"),
    ) {
        LoadingPage(Modifier.fillMaxSize(), focusEnabled = false)
        if (slow) {
            Text(
                text = stringResource(R.string.personal_discover_slow),
                color = PlayerTheme.Content,
                fontSize = PlayerTheme.BodySize,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = PlayerTheme.BottomPadding),
            )
        }
    }
}
