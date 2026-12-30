package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the grids without tabs. Filtered libraries, "view more" of a home row,
 * lists of items, genres & studios
 */

import android.annotation.SuppressLint
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.createGenreDestination
import com.github.damontecres.wholphin.data.model.createStudioDestination
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.OneTimeLaunchedEffect
import com.github.damontecres.wholphin.ui.components.ContextMenuProvider
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.GenreViewModel
import com.github.damontecres.wholphin.ui.components.ItemGridViewModel
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.StudioViewModel
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsPoster
import com.github.damontecres.wholphin.ui.components.ViewOptionsWide
import com.github.damontecres.wholphin.ui.components.rememberContextMenu
import com.github.damontecres.wholphin.ui.data.VideoSortOptions
import com.github.damontecres.wholphin.ui.detail.CardGridItem
import com.github.damontecres.wholphin.ui.detail.HomeRowGridViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.preferences.PreferencesViewModel
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.TakesFocus
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ItemSortBy
import java.util.UUID

private const val CATEGORY_COLUMNS = 4
private val CategorySpacing = 16.dp

/** A library without tabs, or one already filtered such as a genre's */
@Composable
fun FilteredLibraryPage(
    preferences: UserPreferences,
    itemId: UUID,
    usePosters: Boolean,
    recursive: Boolean,
    playEnabled: Boolean,
    modifier: Modifier = Modifier,
    filter: CollectionFolderFilter = CollectionFolderFilter(),
    filterOptions: List<ItemFilterBy<*>> = DefaultFilterOptions,
    sortOptions: List<ItemSortBy> = VideoSortOptions,
    defaultViewOptions: ViewOptions = if (usePosters) ViewOptionsPoster else ViewOptionsWide,
    /** False where the app opens a title without its place in the list */
    passIndex: Boolean = true,
    preferencesViewModel: PreferencesViewModel = hiltViewModel(),
) {
    val model =
        folderModel(
            itemId = itemId,
            initialFilter = filter,
            recursive = recursive,
            sortOptions = sortOptions,
            filterOptions = filterOptions,
            playEnabled = playEnabled,
            defaultViewOptions = defaultViewOptions,
            onClickItem = { index, item ->
                preferencesViewModel.navigationManager.navigateTo(item.destination(index.takeIf { passIndex }))
            },
        )
    val item = (model.state.item as? DataLoadingState.Success)?.data
    LibraryScaffold(
        preferences = preferences,
        title =
            filter.nameOverride
                ?: item?.name
                ?: item?.data?.collectionType?.name
                ?: stringResource(R.string.collection).takeIf { model.state.item is DataLoadingState.Success },
        model = model,
        modifier = modifier,
        // A library of the menu, not a filtered one nor a folder inside one
        section = filter == CollectionFolderFilter() && item != null && item.type != BaseItemKind.FOLDER,
    )
}

/** A grid of titles which is what it is: no order, filters or view options, as in the app */
@Composable
private fun PlainGrid(
    preferences: UserPreferences,
    title: String,
    items: List<BaseItem?>,
    columns: Int,
    viewOptions: ViewOptions,
    initialPosition: Int,
    provider: ContextMenuProvider,
    onClickItem: (Int, BaseItem) -> Unit,
    onClickPlay: (Int, BaseItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contextMenu = rememberContextMenu(preferences, provider)
    var position by rememberSaveable { mutableIntStateOf(initialPosition) }
    val focusRequester = remember { FocusRequester() }
    val mainMenu = LocalMainMenu.current
    LaunchedEffect(Unit) { requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { focusRequester } }
    LibraryScaffold(preferences = preferences, title = title, model = null, modifier = modifier) {
        LibraryGrid(
            items = items,
            columns = columns,
            spacing = viewOptions.spacing.dp,
            aspectRatio = viewOptions.aspectRatio.ratio,
            onClickItem = { index, item ->
                position = index
                onClickItem(index, item)
            },
            onLongClickItem = { index, item ->
                position = index
                contextMenu.showContextMenu(index, item)
            },
            onClickPlay = onClickPlay,
            letterPosition = { -1 },
            focusRequester = focusRequester,
            showLetters = false,
            initialPosition = Snapshot.withoutReadObservation { position.coerceIn(0, (items.size - 1).coerceAtLeast(0)) },
            onPosition = { _, index -> position = index },
            modifier = Modifier.padding(GridSides),
        ) { details, cell ->
            LibraryCard(
                item = details.item,
                width = cell.width,
                height = cell.height,
                fillWidth = cell.widthPx,
                viewOptions = viewOptions,
                showTitle = true,
                onClick = details.onClick,
                onLongClick = details.onLongClick,
                modifier = details.mod.testTag("card_${details.index}"),
            )
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
        contextMenu.Compose()
    }
}

/** "View more" of a home row */
@Composable
fun HomeRowLibraryPage(
    preferences: UserPreferences,
    destination: Destination.MoreHomeRow,
    modifier: Modifier = Modifier,
    viewModel: HomeRowGridViewModel =
        hiltViewModel<HomeRowGridViewModel, HomeRowGridViewModel.Factory>(
            creationCallback = { it.create(destination.title, destination.config) },
        ),
) {
    val state by viewModel.state.collectAsState()
    val title = destination.title.getString()
    when (val st = state.loading) {
        is HomeRowLoadingState.Error -> {
            ErrorMessage(st.message, st.exception, modifier.fillMaxSize())
        }

        is HomeRowLoadingState.Loading,
        is HomeRowLoadingState.Pending,
        -> {
            LoadingPage(modifier.fillMaxSize())
        }

        is HomeRowLoadingState.Success -> {
            when (val config = destination.config) {
                is HomeRowConfig.Genres -> {
                    LibraryScaffold(preferences = preferences, title = title, model = null, modifier = modifier) {
                        GenreGrid(
                            itemId = config.parentId,
                            includeItemTypes = null,
                            collectionType = CollectionType.UNKNOWN,
                            initialPosition = destination.initialPosition,
                        )
                    }
                }

                is HomeRowConfig.Studios -> {
                    LibraryScaffold(preferences = preferences, title = title, model = null, modifier = modifier) {
                        StudioGrid(
                            itemId = config.parentId,
                            includeItemTypes = null,
                            initialPosition = destination.initialPosition,
                        )
                    }
                }

                else -> {
                    val viewOptions = config.viewOptions
                    PlainGrid(
                        preferences = preferences,
                        title = title,
                        items = st.items,
                        columns = if (viewOptions.aspectRatio.ratio > 1f) 4 else 6,
                        viewOptions =
                            ViewOptions(
                                spacing = viewOptions.spacing,
                                contentScale = viewOptions.contentScale,
                                aspectRatio = viewOptions.aspectRatio,
                                imageType = viewOptions.imageType,
                            ),
                        initialPosition = destination.initialPosition,
                        provider = viewModel,
                        onClickItem = { index, item -> viewModel.navigateTo(item.destination(index)) },
                        onClickPlay = { _, _ -> },
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

/** A list of items, such as all the extras of a title */
@Composable
fun ItemLibraryPage(
    preferences: UserPreferences,
    destination: Destination.ItemGrid<*>,
    modifier: Modifier = Modifier,
    viewModel: ItemGridViewModel =
        hiltViewModel<ItemGridViewModel, ItemGridViewModel.Factory>(
            creationCallback = { it.create(destination) },
        ),
) {
    val state by viewModel.state.collectAsState()
    when (val st = state.items) {
        is DataLoadingState.Error -> {
            ErrorMessage(st, modifier)
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        is DataLoadingState.Success<List<BaseItem?>> -> {
            PlainGrid(
                preferences = preferences,
                title = destination.title.getString(),
                items = st.data,
                columns = destination.viewOptions.columns,
                viewOptions = ViewOptions(spacing = destination.viewOptions.spacing, aspectRatio = destination.viewOptions.aspectRatio),
                initialPosition = destination.initialPosition,
                provider = viewModel,
                onClickItem = { index, item -> viewModel.navigateTo(item.destination(index)) },
                onClickPlay = { _, item -> viewModel.navigateTo(Destination.Playback(item)) },
                modifier = modifier,
            )
        }
    }
}

/** The genres of a library */
@Composable
internal fun GenreGrid(
    itemId: UUID,
    includeItemTypes: List<BaseItemKind>?,
    collectionType: CollectionType,
    modifier: Modifier = Modifier,
    initialPosition: Int = 0,
    viewModel: GenreViewModel =
        hiltViewModel<GenreViewModel, GenreViewModel.Factory>(
            creationCallback = { it.create(itemId, includeItemTypes) },
        ),
) {
    val cardWidthPx = rememberCategoryWidth()
    OneTimeLaunchedEffect { viewModel.init(cardWidthPx) }
    val state by viewModel.state.collectAsState()
    when (val st = state.item) {
        DataLoadingState.Pending,
        DataLoadingState.Loading,
        -> {
            LoadingPage(modifier.focusable())
        }

        is DataLoadingState.Error -> {
            TakesFocus { ErrorMessage(st, modifier.then(it)) }
        }

        is DataLoadingState.Success<BaseItem> -> {
            CategoryGrid(
                items = state.genres,
                letterPosition = viewModel::positionOfLetter,
                initialPosition = initialPosition,
                modifier = modifier,
                onClick = { genre ->
                    viewModel.navigationManager.navigateTo(
                        createGenreDestination(
                            genreId = genre.id,
                            genreName = genre.name,
                            parentId = itemId,
                            parentName = st.data.title,
                            includeItemTypes = includeItemTypes,
                            collectionType = collectionType,
                        ),
                    )
                },
            ) { genre, cell, click, mod ->
                CategoryCard(genre.id, genre.name, genre.imageUrl, true, cell.width, cell.height, click, {}, mod)
            }
        }
    }
}

/** The studios of a library */
@Composable
internal fun StudioGrid(
    itemId: UUID,
    includeItemTypes: List<BaseItemKind>?,
    modifier: Modifier = Modifier,
    initialPosition: Int = 0,
    viewModel: StudioViewModel =
        hiltViewModel<StudioViewModel, StudioViewModel.Factory>(
            creationCallback = { it.create(itemId, includeItemTypes) },
        ),
) {
    val cardWidthPx = rememberCategoryWidth()
    OneTimeLaunchedEffect { viewModel.init(cardWidthPx) }
    val state by viewModel.state.collectAsState()
    when (val st = state.item) {
        DataLoadingState.Pending,
        DataLoadingState.Loading,
        -> {
            LoadingPage(modifier.focusable())
        }

        is DataLoadingState.Error -> {
            TakesFocus { ErrorMessage(st, modifier.then(it)) }
        }

        is DataLoadingState.Success<BaseItem> -> {
            CategoryGrid(
                items = state.studios,
                letterPosition = viewModel::positionOfLetter,
                initialPosition = initialPosition,
                modifier = modifier,
                onClick = { studio ->
                    viewModel.navigationManager.navigateTo(
                        createStudioDestination(
                            studioId = studio.id,
                            name = studio.name,
                            parentId = itemId,
                            parentName = st.data.title,
                            includeItemTypes = includeItemTypes,
                        ),
                    )
                },
            ) { studio, cell, click, mod ->
                CategoryCard(studio.id, studio.name, studio.imageUrl, false, cell.width, cell.height, click, {}, mod)
            }
        }
    }
}

/** The width of the pictures to request, the same as the app's so they are cached once */
@SuppressLint("ConfigurationScreenWidthHeight") // As the app computes it, or the pictures differ by a pixel
@Composable
private fun rememberCategoryWidth(): Int {
    val density = LocalDensity.current
    val screen = LocalConfiguration.current.screenWidthDp.dp
    return remember(density, screen) {
        with(density) { (screen - (2 * 16.dp + 3 * CategorySpacing)).div(CATEGORY_COLUMNS).roundToPx() }
    }
}

@Composable
internal fun <T : CardGridItem> CategoryGrid(
    items: List<T>,
    letterPosition: suspend (Char) -> Int,
    initialPosition: Int,
    onClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable (T, CellSize, () -> Unit, Modifier) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val mainMenu = LocalMainMenu.current
    LaunchedEffect(Unit) { requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { focusRequester } }
    if (items.isEmpty()) {
        TakesFocus { Box(modifier.fillMaxSize().then(it), contentAlignment = Alignment.Center) { EmptyText() } }
        return
    }
    LibraryGrid(
        items = items,
        columns = CATEGORY_COLUMNS,
        spacing = CategorySpacing,
        aspectRatio = AspectRatios.WIDE,
        onClickItem = { _, item -> onClick(item) },
        onLongClickItem = { _, _ -> },
        onClickPlay = { _, _ -> },
        letterPosition = letterPosition,
        focusRequester = focusRequester,
        showLetters = true,
        initialPosition = initialPosition,
        onPosition = { _, _ -> },
        modifier = modifier.padding(GridSides),
    ) { details, cell ->
        details.item?.let { card(it, cell, details.onClick, details.mod.testTag("card_${details.index}")) }
    }
}
