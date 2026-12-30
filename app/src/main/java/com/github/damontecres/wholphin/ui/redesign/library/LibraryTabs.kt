package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the libraries with tabs, films & series, and the favorites. Tabs, their
 * contents & the remembered one are the app's
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultForFavoritesFilterOptions
import com.github.damontecres.wholphin.data.filter.MovieLibraryFilterOptions
import com.github.damontecres.wholphin.data.filter.TvLibraryFilterOptions
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.OneTimeLaunchedEffect
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.components.TabViewModel
import com.github.damontecres.wholphin.ui.components.ViewOptionsPoster
import com.github.damontecres.wholphin.ui.components.defaultViewOptions
import com.github.damontecres.wholphin.ui.data.MovieSortOptions
import com.github.damontecres.wholphin.ui.data.SeriesSortOptions
import com.github.damontecres.wholphin.ui.data.VideoSortOptions
import com.github.damontecres.wholphin.ui.data.rememberSortOptions
import com.github.damontecres.wholphin.ui.detail.FavoritesLoadingState
import com.github.damontecres.wholphin.ui.detail.FavoritesViewModel
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.FocusTab
import com.github.damontecres.wholphin.ui.redesign.FocusTabs
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.TakesFocus
import com.github.damontecres.wholphin.ui.redesign.recommended.RecommendedRows
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.toServerString
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import timber.log.Timber
import java.util.UUID

/** The library's name, known before any tab has loaded, and where its titles lead */
@HiltViewModel(assistedFactory = LibraryPageViewModel.Factory::class)
class LibraryPageViewModel
    @AssistedInject
    constructor(
        private val api: ApiClient,
        val navigationManager: NavigationManager,
        @Assisted private val itemId: UUID,
    ) : ViewModel() {
        @AssistedFactory
        interface Factory {
            fun create(itemId: UUID): LibraryPageViewModel
        }

        private val _name = MutableStateFlow<String?>(null)
        val name: StateFlow<String?> = _name

        init {
            viewModelScope.launchIO {
                try {
                    _name.value =
                        api.libraryApi
                            .getItem(itemId = itemId)
                            .content.name
                } catch (ex: Exception) {
                    Timber.w(ex, "Error getting the name of %s", itemId)
                }
            }
        }
    }

/** The tabs, looking & moving like the seasons of a series. They open with OK, as in the app */
@Composable
internal fun LibraryTabRow(
    tabs: List<TabDetails>,
    selected: Int,
    onOpen: (Int) -> Unit,
) {
    CompositionLocalProvider(LocalStartMargin provides TabMargin) {
        FocusTabs(
            tabs = tabs.map { FocusTab(it.title.getString()) },
            chosen = selected,
            // The focus alone opens nothing here
            onChoose = {},
            onConfirm = onOpen,
            tabModifier = { Modifier.focusRequester(tabs[it].tabFocusRequester).testTag("tab_$it") },
            // Nothing is past the last tab: room for it would make them scroll beside the keys
            endMargin = 0.dp,
        )
    }
}

@Composable
private fun rememberTab(
    itemId: UUID,
    count: Int,
    viewModel: TabViewModel =
        hiltViewModel<TabViewModel, TabViewModel.Factory>(
            key = "$itemId-$count",
            creationCallback = { it.create(itemId.toString(), count) },
        ),
): Pair<Int, (Int) -> Unit> {
    val selected by viewModel.state.collectAsState()
    return selected to viewModel::updateSelectedTabIndex
}

/** The film library: Recommended, Library, Collections & Genres */
@Composable
fun MovieLibraryPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: LibraryPageViewModel = libraryPageViewModel(destination.itemId),
) {
    val tabs =
        remember {
            listOf(
                TabDetails(R.string.recommended),
                TabDetails(R.string.library),
                TabDetails(R.string.collections),
                TabDetails(R.string.genres),
            )
        }
    val name by viewModel.name.collectAsState()
    val (selected, select) = rememberTab(destination.itemId, tabs.size)
    var showHeader by rememberSaveable { mutableStateOf(true) }
    val tab = tabs.getOrNull(selected)
    if (tab == null) {
        LoadingPage(modifier, focusEnabled = false)
        return
    }
    val content = Modifier.fillMaxSize().focusRequester(tab.contentFocusRequester)
    val model =
        when (selected) {
            1 -> {
                folderModel(
                    itemId = destination.itemId,
                    viewModelKey = "${destination.itemId}_library",
                    initialFilter = CollectionFolderFilter(filter = GetItemsFilter(includeItemTypes = listOf(BaseItemKind.MOVIE))),
                    recursive = true,
                    sortOptions = MovieSortOptions,
                    filterOptions = MovieLibraryFilterOptions,
                    defaultViewOptions = ViewOptionsPoster,
                    playEnabled = true,
                    countPlural = R.plurals.personal_count_movies,
                    onClickItem = { _, item -> viewModel.navigationManager.navigateTo(item.destination()) },
                )
            }

            2 -> {
                folderModel(
                    itemId = destination.itemId,
                    viewModelKey = "${destination.itemId}_collection",
                    initialFilter = CollectionFolderFilter(filter = GetItemsFilter(includeItemTypes = listOf(BaseItemKind.BOX_SET))),
                    recursive = true,
                    sortOptions = VideoSortOptions,
                    defaultViewOptions = ViewOptionsPoster,
                    playEnabled = false,
                    onClickItem = { _, item -> viewModel.navigationManager.navigateTo(item.destination()) },
                )
            }

            else -> {
                null
            }
        }
    LibraryScaffold(
        preferences = preferences,
        title = name,
        section = true,
        model = model,
        modifier = modifier,
        tabs = { LibraryTabRow(tabs, selected, select) },
        emptyFocus = tab.tabFocusRequester,
        headerVisible = showHeader,
        veil = if (selected == 0) PageVeil.Home else PageVeil.Page,
    ) {
        if (selected == 0) {
            RecommendedRows(
                preferences = preferences,
                destination = destination,
                series = false,
                onFocusPosition = { showHeader = it.row < 1 },
                modifier = content,
            )
        } else {
            LaunchedEffect(Unit) { showHeader = true }
            GenreGrid(
                itemId = destination.itemId,
                includeItemTypes = listOf(BaseItemKind.MOVIE),
                collectionType = CollectionType.MOVIES,
                modifier = content,
            )
        }
    }
}

/** The series library: Recommended, Library, Genres & Studios */
@Composable
fun TvLibraryPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: LibraryPageViewModel = libraryPageViewModel(destination.itemId),
) {
    val tabs =
        remember {
            listOf(
                TabDetails(R.string.recommended),
                TabDetails(R.string.library),
                TabDetails(R.string.genres),
                TabDetails(R.string.studios),
            )
        }
    val name by viewModel.name.collectAsState()
    val (selected, select) = rememberTab(destination.itemId, tabs.size)
    var showHeader by rememberSaveable { mutableStateOf(true) }
    val tab = tabs.getOrNull(selected)
    if (tab == null) {
        LoadingPage(modifier, focusEnabled = false)
        return
    }
    val content = Modifier.fillMaxSize().focusRequester(tab.contentFocusRequester)
    val model =
        if (selected == 1) {
            folderModel(
                itemId = destination.itemId,
                initialFilter = CollectionFolderFilter(filter = GetItemsFilter(includeItemTypes = listOf(BaseItemKind.SERIES))),
                recursive = true,
                sortOptions = SeriesSortOptions,
                filterOptions = TvLibraryFilterOptions,
                defaultViewOptions = ViewOptionsPoster,
                playEnabled = false,
                countPlural = R.plurals.personal_count_series,
                onClickItem = { _, item -> viewModel.navigationManager.navigateTo(item.destination()) },
            )
        } else {
            null
        }
    LibraryScaffold(
        preferences = preferences,
        title = name,
        section = true,
        model = model,
        modifier = modifier,
        tabs = { LibraryTabRow(tabs, selected, select) },
        emptyFocus = tab.tabFocusRequester,
        headerVisible = showHeader,
        veil = if (selected == 0) PageVeil.Home else PageVeil.Page,
    ) {
        when (selected) {
            0 -> {
                RecommendedRows(
                    preferences = preferences,
                    destination = destination,
                    series = true,
                    onFocusPosition = { showHeader = it.row < 1 },
                    modifier = content,
                )
            }

            2 -> {
                LaunchedEffect(Unit) { showHeader = true }
                GenreGrid(
                    itemId = destination.itemId,
                    includeItemTypes = listOf(BaseItemKind.SERIES),
                    collectionType = CollectionType.TVSHOWS,
                    modifier = content,
                )
            }

            else -> {
                LaunchedEffect(Unit) { showHeader = true }
                StudioGrid(
                    itemId = destination.itemId,
                    includeItemTypes = listOf(BaseItemKind.SERIES),
                    modifier = content,
                )
            }
        }
    }
}

@Composable
private fun libraryPageViewModel(itemId: UUID): LibraryPageViewModel =
    hiltViewModel<LibraryPageViewModel, LibraryPageViewModel.Factory>(
        key = "page_${itemId.toServerString()}",
        creationCallback = { it.create(itemId) },
    )

/** Favorites, one tab for each kind which has some */
@Composable
fun FavoritesLibraryPage(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    OneTimeLaunchedEffect { viewModel.init() }
    val state by viewModel.state.collectAsState()

    when (val s = state.loadingState) {
        is FavoritesLoadingState.Error -> {
            TakesFocus { ErrorMessage(s.message, s.exception, modifier.then(it)) }
        }

        FavoritesLoadingState.Loading,
        FavoritesLoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        FavoritesLoadingState.NoFavorites -> {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { requestFocusUntilTaken { focusRequester } }
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier.fillMaxSize().focusRequester(focusRequester).focusable(),
            ) {
                EmptyText(stringResource(R.string.no_favorites_found))
            }
        }

        FavoritesLoadingState.Success -> {
            val type = state.tabKey
            val tab = state.tabs[type]
            val collectionState = state.favorites[type]
            val model =
                if (collectionState != null) {
                    val provider = remember(type) { viewModel.createTypedProvider(type) }
                    LibraryModel(
                        key = "favorites_$type",
                        state = collectionState,
                        actions = provider,
                        provider = provider,
                        itemId = remember(type) { viewModel.libraryDisplayItemId(type) },
                        recursive = true,
                        sortOptions = rememberSortOptions(type),
                        filterOptions = DefaultForFavoritesFilterOptions,
                        playEnabled = false,
                        defaultViewOptions = type.defaultViewOptions,
                        savedPosition = 0,
                        onPosition = {},
                        onClickItem = { _, item -> viewModel.navigationManager.navigateTo(item.destination()) },
                        countPlural =
                            when (type) {
                                BaseItemKind.MOVIE -> R.plurals.personal_count_movies
                                BaseItemKind.SERIES -> R.plurals.personal_count_series
                                else -> R.plurals.personal_count_items
                            },
                    )
                } else {
                    null
                }
            LibraryScaffold(
                preferences = preferences,
                title = stringResource(R.string.favorites),
                section = true,
                model = model,
                modifier = modifier,
                tabs = {
                    val kinds = state.tabs.keys.toList()
                    LibraryTabRow(
                        tabs = state.tabs.values.toList(),
                        selected = kinds.indexOf(type),
                        onOpen = { viewModel.updateSelectedTabKey(kinds[it]) },
                    )
                },
                emptyFocus = tab?.tabFocusRequester,
            )
        }
    }
}
