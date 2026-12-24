package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The pages of the new interface with their menu, in place of the app's side drawer: no column of
 * icons, the page has the whole screen. What the menu shows & does comes from the drawer's view model
 */

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.SetupDestination
import com.github.damontecres.wholphin.ui.components.TimeDisplay
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.DestinationContent
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.nav.NavDrawerViewModel
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.setup.UserIconCardImage
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType

// The indexes NavDrawerViewModel gives to the entries which are not in its lists
internal const val HOME_INDEX = -1
internal const val SEARCH_INDEX = -2
internal const val NOW_PLAYING_INDEX = -3

/** As [com.github.damontecres.wholphin.ui.nav.NavDrawer], for the new interface */
@Composable
fun MainMenuPage(
    destination: Destination,
    preferences: UserPreferences,
    user: JellyfinUser,
    server: JellyfinServer,
    onClearBackdrop: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NavDrawerViewModel =
        hiltViewModel(
            LocalView.current.findViewTreeViewModelStoreOwner()!!,
            key = "${server.id}_${user.id}",
        ),
) {
    LaunchedEffect(Unit) { viewModel.updateSelectedIndex() }
    val serviceState by viewModel.serviceState.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val imageUrl = remember(user) { viewModel.getUserImage(user) }
    MainMenuScaffold(
        destination = destination,
        items = serviceState,
        state = state,
        userName = user.name ?: user.id.toString(),
        userImage = {
            UserIconCardImage(id = user.id, name = user.name, imageUrl = imageUrl, modifier = Modifier.size(24.dp))
        },
        onProfile = { viewModel.navigateToSetup(SetupDestination.UserList(server)) },
        onNowPlaying = {
            viewModel.setIndex(NOW_PLAYING_INDEX)
            viewModel.navigationManager.navigateTo(Destination.NowPlaying)
        },
        onSearch = {
            viewModel.setIndex(SEARCH_INDEX)
            viewModel.navigationManager.navigateToFromDrawer(Destination.Search())
        },
        onHome = {
            viewModel.setIndex(HOME_INDEX)
            if (destination is Destination.Home) {
                viewModel.navigationManager.reloadHome()
                onClearBackdrop()
            } else {
                viewModel.navigationManager.goToHome()
            }
        },
        onItem = viewModel::onClickDrawerItem,
        onCollapse = { viewModel.setShowMore(false) },
        onSettings = {
            viewModel.navigationManager.navigateTo(
                Destination.Settings(PreferenceScreenOption.BASIC),
            )
        },
        showClock = preferences.appPreferences.interfacePreferences.showClock,
        modifier = modifier,
    ) { contentModifier ->
        DestinationContent(
            destination = destination,
            preferences = preferences,
            onClearBackdrop = onClearBackdrop,
            modifier = contentModifier,
        )
    }
}

/**
 * The room a page leaves at its sides. The margin of the new pages is 48 dp: the ones which have the
 * whole screen use [LocalStartMargin], so their rows reach its edge. The libraries already have 16 dp
 * of their own
 */
internal fun pagePadding(destination: Destination): PaddingValues =
    when {
        isWholeScreen(destination) -> PaddingValues(0.dp)

        // A playlist's page leaves its own room: whether it is a music one is only known once loaded
        destination is Destination.MediaItem && destination.type == BaseItemKind.PLAYLIST -> PaddingValues(0.dp)

        isLibraryPage(destination) -> PaddingValues(horizontal = PlayerTheme.ScreenPadding - 16.dp)

        else -> PaddingValues(start = PlayerTheme.ScreenPadding, end = 16.dp)
    }

/** The Home, the details, the collections, the search, the people, Discover & the settings: all the screen */
private fun isWholeScreen(destination: Destination): Boolean =
    isDetailsPage(destination) ||
        destination is Destination.Search ||
        destination is Destination.Settings ||
        destination is Destination.SubtitleSettings ||
        destination == Destination.CardSettings ||
        destination == Destination.UserAppPreferences ||
        destination is Destination.DiscoveredItem ||
        destination == Destination.Discover ||
        destination is Destination.DiscoverMoreResult ||
        (
            destination is Destination.MediaItem &&
                destination.type in setOf(BaseItemKind.PERSON, BaseItemKind.BOX_SET)
        )

private fun isDetailsPage(destination: Destination): Boolean =
    destination is Destination.Home ||
        destination is Destination.SeriesOverview ||
        (
            destination is Destination.MediaItem &&
                destination.type in
                setOf(BaseItemKind.MOVIE, BaseItemKind.VIDEO, BaseItemKind.MUSIC_VIDEO, BaseItemKind.SERIES)
        )

private val oldFolderTypes =
    setOf(CollectionType.LIVETV, CollectionType.MUSIC, CollectionType.HOMEVIDEOS, CollectionType.PHOTOS)

private fun isLibraryPage(destination: Destination): Boolean =
    when (destination) {
        is Destination.FilteredCollection, is Destination.MoreHomeRow, is Destination.ItemGrid<*>, Destination.Favorites -> {
            true
        }

        is Destination.MediaItem -> {
            destination.type in setOf(BaseItemKind.COLLECTION_FOLDER, BaseItemKind.FOLDER, BaseItemKind.USER_VIEW) &&
                destination.collectionType !in oldFolderTypes
        }

        else -> {
            false
        }
    }

private fun iconOf(item: NavDrawerItem): Int =
    when (item) {
        NavDrawerItem.Favorites -> {
            R.drawable.personal_ic_favorite
        }

        NavDrawerItem.More -> {
            R.drawable.personal_ic_more
        }

        NavDrawerItem.Discover -> {
            R.drawable.personal_ic_discover
        }

        is ServerNavDrawerItem -> {
            when (item.type) {
                CollectionType.TVSHOWS -> R.drawable.personal_ic_tv
                CollectionType.HOMEVIDEOS -> R.drawable.personal_ic_video
                CollectionType.LIVETV -> R.drawable.personal_ic_live_tv
                CollectionType.MUSIC -> R.drawable.personal_ic_music
                CollectionType.BOXSETS -> R.drawable.personal_ic_collections
                CollectionType.PLAYLISTS -> R.drawable.personal_ic_playlists
                else -> R.drawable.personal_ic_movies
            }
        }
    }

/** The icon of the section whose index is [selected] */
private fun sectionIcon(
    selected: Int,
    items: NavDrawerItemState,
): Int =
    when (selected) {
        HOME_INDEX -> R.drawable.personal_ic_home
        SEARCH_INDEX -> R.drawable.personal_ic_search
        NOW_PLAYING_INDEX -> R.drawable.personal_ic_now_playing
        else -> (items.items + items.moreItems).getOrNull(selected)?.let(::iconOf) ?: R.drawable.personal_ic_home
    }

/**
 * The page at full width, the menu over it, and what opens the menu: the key towards the start from
 * the page's edge (a new press, never a held one), Back on Home, or the name of the section
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun MainMenuScaffold(
    destination: Destination,
    items: NavDrawerItemState,
    state: NavDrawerState,
    userName: String,
    userImage: @Composable () -> Unit,
    onProfile: () -> Unit,
    onNowPlaying: () -> Unit,
    onSearch: () -> Unit,
    onHome: () -> Unit,
    onItem: (Int, NavDrawerItem) -> Unit,
    onCollapse: () -> Unit,
    onSettings: () -> Unit,
    showClock: Boolean,
    modifier: Modifier = Modifier,
    menu: MainMenu = remember { MainMenu() },
    content: @Composable (Modifier) -> Unit,
) {
    val atHome = destination is Destination.Home
    val icon = sectionIcon(state.selectedIndex, items)
    SideEffect { menu.sectionIcon = icon }

    // Back on Home opens the menu; a second one leaves the app, as without the menu
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var leaving by remember { mutableStateOf(false) }
    BackHandler(enabled = atHome && !menu.isOpen && !leaving) { menu.open() }
    LaunchedEffect(leaving) {
        if (leaving) {
            back?.onBackPressed()
            leaving = false
        }
    }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
    // Whether the key towards the menu is being held: it then stops on the first element
    val held = remember { booleanArrayOf(false) }

    Box(
        modifier =
            modifier.onPreviewKeyEvent {
                if (it.key == towardsStart && it.type == KeyEventType.KeyDown) held[0] = it.nativeKeyEvent.repeatCount > 0
                false
            },
    ) {
        // The focus finds this when nothing else is towards the start. It never takes it: it opens the
        // menu, and what had the focus keeps it
        Box(
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    // Just off the screen: towards the start of anything, even of what is at its edge
                    .offset(x = (-1).dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .focusProperties {
                        onEnter = {
                            val towards =
                                requestedFocusDirection == if (rtl) FocusDirection.Right else FocusDirection.Left
                            cancelFocusChange()
                            if (towards && !held[0]) menu.open()
                        }
                    }.focusGroup()
                    .testTag("menu_edge"),
        ) {
            Box(Modifier.fillMaxSize().focusable())
        }
        CompositionLocalProvider(LocalMainMenu provides menu) {
            val padding = pagePadding(destination)
            val pageModifier = Modifier.fillMaxSize().padding(padding)
            // One place for both kinds of page, so that changing kind does not build the page anew
            val margin = if (isWholeScreen(destination)) PlayerTheme.ScreenPadding else LocalStartMargin.current
            CompositionLocalProvider(LocalStartMargin provides margin) { content(pageModifier) }
        }
        if (showClock) {
            TimeDisplay()
        }
    }

    if (menu.isOpen) {
        val selected = state.selectedIndex
        val moreLabel = stringResource(R.string.more)
        val context = LocalContext.current

        fun choose(action: () -> Unit) {
            menu.close()
            action()
        }

        fun entry(
            index: Int,
            item: NavDrawerItem,
        ) = MenuEntry(
            key = item.id,
            label = item.name(context),
            icon = iconOf(item),
            current = selected == index,
            onClick = { choose { onItem(index, item) } },
        )

        val entries =
            buildList {
                if (items.nowPlayingEnabled) {
                    add(
                        MenuEntry(
                            key = "now_playing",
                            label = stringResource(R.string.now_playing),
                            subtitle = items.nowPlayingTitle,
                            icon = R.drawable.personal_ic_now_playing,
                            current = selected == NOW_PLAYING_INDEX,
                            onClick = { choose(onNowPlaying) },
                        ),
                    )
                }
                add(
                    MenuEntry(
                        key = "search",
                        label = stringResource(R.string.search),
                        icon = R.drawable.personal_ic_search,
                        current = selected == SEARCH_INDEX,
                        onClick = { choose(onSearch) },
                    ),
                )
                add(
                    MenuEntry(
                        key = "home",
                        label = stringResource(R.string.home),
                        icon = R.drawable.personal_ic_home,
                        current = selected == HOME_INDEX,
                        onClick = { choose(onHome) },
                    ),
                )
                items.items.forEachIndexed { index, item -> add(entry(index, item)) }
                if (items.moreItems.isNotEmpty()) {
                    add(
                        MenuEntry(
                            key = NavDrawerItem.More.id,
                            label = moreLabel,
                            icon = R.drawable.personal_ic_more,
                            expanded = state.moreExpanded,
                            // It opens in the menu, which stays
                            onClick = { onItem(items.items.size, NavDrawerItem.More) },
                        ),
                    )
                    if (state.moreExpanded) {
                        items.moreItems.forEachIndexed { index, item -> add(entry(index + items.items.size, item)) }
                    }
                }
                add(
                    MenuEntry(
                        key = "settings",
                        label = stringResource(R.string.settings),
                        icon = R.drawable.personal_ic_settings,
                        onClick = { choose(onSettings) },
                    ),
                )
            }
        MainMenuPanel(
            profile = userImage,
            profileName = userName,
            onProfile = { choose(onProfile) },
            entries = entries,
            onDismiss = {
                when {
                    state.moreExpanded -> {
                        onCollapse()
                    }

                    else -> {
                        menu.close()
                        if (atHome) leaving = true
                    }
                }
            },
            onClose = menu::close,
        )
    }
}
