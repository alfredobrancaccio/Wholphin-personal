package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * The pages of the new interface with their menu, in place of the app's side drawer: no column of
 * icons, the page has the whole screen. What the menu shows & does comes from the drawer's view model
 */

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.SetupDestination
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.TimeDisplay
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.DestinationContent
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.nav.NavDrawerViewModel
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.redesign.FocusRescue
import com.github.damontecres.wholphin.ui.redesign.ImageQueue
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalPageFocus
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.PageFocus
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.mainMenuKey
import com.github.damontecres.wholphin.ui.redesign.together.LocalTogether
import com.github.damontecres.wholphin.ui.redesign.together.TogetherEntering
import com.github.damontecres.wholphin.ui.redesign.together.rememberTogether
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import timber.log.Timber
import java.util.UUID

// The indexes NavDrawerViewModel gives to the entries which are not in its lists
internal const val HOME_INDEX = -1
internal const val SEARCH_INDEX = -2
internal const val NOW_PLAYING_INDEX = -3

internal const val PROFILE = "profile"

/** The group the menu keeps at the foot of the screen */
internal const val SETTINGS_GROUP = "settings"

private const val GROUPS_REFRESH_MS = 10_000L

/**
 * The picture of the user, null until it is there & when there is none. Loaded once & small, after the
 * cards: when the menu opens it is there already, so the name never moves
 */
@Composable
private fun rememberUserPicture(user: JellyfinUser): ImageBitmap? {
    val images = LocalImageUrlService.current
    val context = LocalContext.current
    val size = with(LocalDensity.current) { MenuPictureSize.roundToPx() }
    val picture by produceState<ImageBitmap?>(null, user.id, size) {
        value = null
        delay(RedesignTokens.STORY_WAIT_MS)
        ImageQueue.afterCards(PICTURE_WAIT_MS)
        val request =
            ImageRequest
                .Builder(context)
                .data(images.getUserImageUrl(user.id))
                .size(size)
                .scale(Scale.FILL)
                .allowHardware(false)
                .build()
        value =
            (SingletonImageLoader.get(context).execute(request) as? SuccessResult)
                ?.image
                ?.toBitmap()
                ?.asImageBitmap()
    }
    return picture
}

private const val PICTURE_WAIT_MS = 5_000L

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
    // Wholphin-Personal: "Watch together"
    val together = rememberTogether()
    TogetherEntering(together)
    val libraryModel = hiltViewModel<AnimationLibrariesViewModel>()
    val contents by libraryModel.animation.libraries.collectAsStateWithLifecycle()
    val chosenIcons by libraryModel.icons.chosen.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalTogether provides together) {
        MainMenuScaffold(
            destination = destination,
            onTogether = {
                viewModel.navigationManager.navigateTo(Destination.Together)
            },
            items = serviceState,
            state = state,
            contents = contents,
            chosenIcons = chosenIcons,
            userName = user.name ?: user.id.toString(),
            userPicture = rememberUserPicture(user),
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
                    // Its image stays until the one of the new title is ready
                    viewModel.navigationManager.reloadHome()
                } else {
                    viewModel.navigationManager.goToHome()
                }
            },
            onItem = viewModel::onClickDrawerItem,
            onSettings = {
                // Already there: the menu closes, no second page
                if (destination !is Destination.Settings) {
                    viewModel.navigationManager.navigateTo(
                        Destination.Settings(PreferenceScreenOption.BASIC),
                    )
                }
            },
            showClock = preferences.appPreferences.interfacePreferences.showClock,
            modifier = modifier,
            onTop = { viewModel.navigationManager.backStack.lastOrNull() == destination },
        ) { contentModifier ->
            CompositionLocalProvider(LocalContextMenuAsPanel provides hasTitleMenus(destination)) {
                DestinationContent(
                    destination = destination,
                    preferences = preferences,
                    onClearBackdrop = onClearBackdrop,
                    modifier = contentModifier,
                )
            }
        }
    }
}

/**
 * The room a page leaves at its sides. The margin of the new pages is 48 dp: the ones which have the
 * whole screen use [LocalStartMargin], so their rows reach its edge
 */
internal fun pagePadding(destination: Destination): PaddingValues =
    when {
        isWholeScreen(destination) -> PaddingValues(0.dp)

        // A playlist's page leaves its own room: whether it is a music one is only known once loaded
        destination is Destination.MediaItem && destination.type == BaseItemKind.PLAYLIST -> PaddingValues(0.dp)

        else -> PaddingValues(start = PlayerTheme.ScreenPadding, end = 16.dp)
    }

/** The Home, the details, the libraries, the collections, the search, the people, Discover & the settings */
private fun isWholeScreen(destination: Destination): Boolean =
    isDetailsPage(destination) ||
        isLibraryPage(destination) ||
        destination is Destination.Search ||
        destination is Destination.Settings ||
        destination is Destination.SubtitleSettings ||
        destination == Destination.CardSettings ||
        destination == Destination.FeaturedSettings ||
        destination == Destination.UserAppPreferences ||
        destination is Destination.DiscoveredItem ||
        destination == Destination.Discover ||
        destination is Destination.DiscoverMoreResult ||
        destination == Destination.License ||
        destination == Destination.UpdateApp ||
        destination == Destination.Debug ||
        destination == Destination.NowPlaying ||
        (
            destination is Destination.MediaItem &&
                destination.type in setOf(BaseItemKind.PERSON, BaseItemKind.BOX_SET)
        )

/** The pages with the image of a title, or its colors, behind them */
internal fun hasBackdrop(destination: Destination): Boolean =
    isDetailsPage(destination) ||
        isLibraryPage(destination) ||
        destination is Destination.DiscoveredItem ||
        destination == Destination.Discover ||
        destination is Destination.DiscoverMoreResult ||
        // Its preview is the Home
        destination == Destination.HomeSettings ||
        (
            destination is Destination.MediaItem &&
                destination.type in
                setOf(BaseItemKind.PERSON, BaseItemKind.BOX_SET, BaseItemKind.PLAYLIST)
        )

internal fun isDetailsPage(destination: Destination): Boolean =
    destination is Destination.Home ||
        destination is Destination.SeriesOverview ||
        (
            destination is Destination.MediaItem &&
                destination.type in
                setOf(
                    BaseItemKind.MOVIE,
                    BaseItemKind.VIDEO,
                    BaseItemKind.MUSIC_VIDEO,
                    BaseItemKind.SERIES,
                    // Shown in the page of its series, or as a video
                    BaseItemKind.EPISODE,
                    BaseItemKind.SEASON,
                    BaseItemKind.MUSIC_ALBUM,
                    BaseItemKind.MUSIC_ARTIST,
                    BaseItemKind.AUDIO,
                )
        )

/** Pages not redesigned yet whose menus open beside the title as in the others, which say it themselves */
private fun hasTitleMenus(destination: Destination): Boolean = destination is Destination.DiscoveredItem

/** A page has asked for the focus by then: only what is left without it after this is helped */
internal const val NO_FOCUS_WAIT_MS = 300L

/** While there is nothing to take it yet, such as a page loading */
private const val NO_FOCUS_RETRY_MS = 100L

/** The kind of page only: nothing about its titles */
private fun kindOf(destination: Destination): String =
    listOfNotNull(destination::class.simpleName, (destination as? Destination.MediaItem)?.type?.name).joinToString("/")

/** Left & Back have their own way there: from the lines to the sections, then to the page before */
internal fun isSettingsPage(destination: Destination): Boolean =
    destination == Destination.HomeSettings ||
        destination is Destination.Settings ||
        destination is Destination.SubtitleSettings ||
        destination == Destination.CardSettings ||
        destination == Destination.FeaturedSettings ||
        destination == Destination.UserAppPreferences

private fun isLibraryPage(destination: Destination): Boolean =
    when (destination) {
        is Destination.FilteredCollection,
        is Destination.MoreHomeRow,
        is Destination.ItemGrid<*>,
        is Destination.Recordings,
        Destination.Favorites,
        -> {
            true
        }

        is Destination.MediaItem -> {
            destination.type in setOf(BaseItemKind.COLLECTION_FOLDER, BaseItemKind.FOLDER, BaseItemKind.USER_VIEW)
        }

        else -> {
            false
        }
    }

/**
 * The page at full width, the menu over it, and what opens the menu: the key towards the start from
 * the page's edge (a new press, never a held one), Back on Home, the name of the section, or ☰ (see
 * [mainMenuKey]). In the settings only ☰ does
 *
 * The page is never left without the focus: see [PageFocus]
 *
 * @param userPicture beside the name, null when there is none
 * @param onTop whether this is the page in front, not one leaving under or over it
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun MainMenuScaffold(
    destination: Destination,
    items: NavDrawerItemState,
    state: NavDrawerState,
    userName: String,
    onProfile: () -> Unit,
    onNowPlaying: () -> Unit,
    onSearch: () -> Unit,
    onHome: () -> Unit,
    onItem: (Int, NavDrawerItem) -> Unit,
    onSettings: () -> Unit,
    showClock: Boolean,
    modifier: Modifier = Modifier,
    userPicture: ImageBitmap? = null,
    menu: MainMenu = remember { MainMenu() },
    onTop: () -> Boolean = { true },
    onTogether: () -> Unit = {},
    /** What the libraries are mostly made of, which gives their automatic icon */
    contents: Map<UUID, LibraryContent> = emptyMap(),
    chosenIcons: Map<UUID, LibraryIcon> = emptyMap(),
    content: @Composable (Modifier) -> Unit,
) {
    val atHome = destination is Destination.Home
    val inSettings = isSettingsPage(destination)
    // Back on Home opens the menu & never leaves: in the menu, Back only closes it
    BackHandler(enabled = atHome && !menu.isOpen) { menu.open() }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
    val pageFocus = remember { PageFocus() }
    val page = remember { FocusRequester() }
    var inPage by remember { mutableStateOf(false) }
    // An arrow with nothing to start from: no wait
    var arrow by remember { mutableStateOf(false) }
    val window = LocalWindowInfo.current
    val currentDestination by rememberUpdatedState(destination)
    val currentOnTop by rememberUpdatedState(onTop)
    val view = LocalView.current
    val focusManager = LocalFocusManager.current

    // Under a window or a panel of its own the page's window is not the focused one. A page may also
    // say it has the focus while its view has none: nothing is then really focused
    fun lost() = !menu.isOpen && window.isWindowFocused && currentOnTop() && (!inPage || !view.hasFocus())

    fun giveBack(): Boolean {
        val phantom = inPage && !view.hasFocus()
        // Compose's focus is emptied first, so that its search does not start from what is not there
        if (phantom) focusManager.clearFocus(force = true)
        return pageFocus.take(page).also {
            if (it) {
                Timber.w(
                    "Page left without focus, given back: page=%s tab=%s phantom=%s",
                    kindOf(currentDestination),
                    pageFocus.tab,
                    phantom,
                )
            }
        }
    }
    DisposableEffect(menu) {
        val remove =
            FocusRescue.add {
                lost().also {
                    if (it && !giveBack()) arrow = true
                }
            }
        onDispose { remove() }
    }
    LaunchedEffect(menu) {
        snapshotFlow { lost() to arrow }.collectLatest { (isLost, pressed) ->
            if (!isLost) return@collectLatest
            if (!pressed) delay(NO_FOCUS_WAIT_MS)
            while (lost() && !giveBack()) delay(NO_FOCUS_RETRY_MS)
            arrow = false
        }
    }
    // The menu, open or leaving, is over everything of the page
    Box(modifier) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent {
                        // A held key stops on the first element
                        if (it.key == towardsStart && it.type == KeyEventType.KeyDown) menu.held = it.nativeKeyEvent.repeatCount > 0
                        false
                    }.mainMenuKey(menu::open),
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
                                // Nothing had it: whatever the arrow, it goes into the page
                                if (!inPage) {
                                    arrow = true
                                } else if (towards && !menu.held && !inSettings) {
                                    menu.open()
                                }
                            }
                        }.focusGroup()
                        .testTag("menu_edge"),
            ) {
                Box(Modifier.fillMaxSize().focusable())
            }
            CompositionLocalProvider(LocalMainMenu provides menu, LocalPageFocus provides pageFocus) {
                val padding = pagePadding(destination)
                val pageModifier = Modifier.fillMaxSize().padding(padding)
                // One place for both kinds of page, so that changing kind does not build the page anew
                val margin = if (isWholeScreen(destination)) PlayerTheme.ScreenPadding else LocalStartMargin.current
                Box(
                    Modifier
                        .focusRequester(page)
                        .onFocusChanged {
                            inPage = it.hasFocus
                            if (it.hasFocus) arrow = false
                        }.focusGroup(),
                ) {
                    CompositionLocalProvider(LocalStartMargin provides margin) { content(pageModifier) }
                }
            }
            if (showClock) {
                TimeDisplay()
            }
        }

        // Wholphin-Personal: the groups there are, asked while the menu is open. The entry coming or going
        // leaves the focus where it is
        val together = LocalTogether.current
        val togetherGroups =
            together
                ?.groups
                ?.collectAsState()
                ?.value
                .orEmpty()
        LaunchedEffect(together, menu.isOpen) {
            while (together != null && menu.isOpen) {
                together.refreshGroups()
                delay(GROUPS_REFRESH_MS)
            }
        }

        // As they were when it opened: no icon changes under the eyes
        val contentsShown = remember(menu.isOpen) { contents }

        // The last thing the menu showed, which is what leaves when it closes
        val shownLast = remember { arrayOfNulls<MenuContent>(1) }
        if (menu.isOpen) {
            val selected = state.selectedIndex
            val context = LocalContext.current

            fun choose(action: () -> Unit) {
                menu.close()
                if (menu.leaving?.invoke(action) != true) action()
            }

            fun entry(
                index: Int,
                item: NavDrawerItem,
            ) = MenuEntry(
                key = item.id,
                label = item.name(context),
                icon = menuIcon(item, contentsShown, chosenIcons),
                current = selected == index,
                onClick = { choose { onItem(index, item) } },
            )

            // The sections the app gives, the libraries, then the rest with what the user put there.
            // Each keeps its index, and inside a group the user's order
            val own = items.items.withIndex().map { it.index to it.value }
            val rest = items.moreItems.mapIndexed { index, item -> index + items.items.size to item }
            val libraries = own.filter { it.second is ServerNavDrawerItem }
            val favorites = own.filter { it.second == NavDrawerItem.Favorites }
            val others = own - libraries.toSet() - favorites.toSet() + rest

            val first =
                buildList {
                    if (items.nowPlayingEnabled) {
                        add(
                            MenuEntry(
                                key = "now_playing",
                                icon = R.drawable.personal_ic_now_playing,
                                label = stringResource(R.string.now_playing),
                                subtitle = items.nowPlayingTitle,
                                current = selected == NOW_PLAYING_INDEX,
                                onClick = { choose(onNowPlaying) },
                            ),
                        )
                    }
                    add(
                        MenuEntry(
                            key = "search",
                            icon = R.drawable.personal_ic_search,
                            label = stringResource(R.string.search),
                            current = selected == SEARCH_INDEX,
                            onClick = { choose(onSearch) },
                        ),
                    )
                    add(
                        MenuEntry(
                            key = "home",
                            icon = R.drawable.personal_ic_menu_home,
                            label = stringResource(R.string.home),
                            current = selected == HOME_INDEX,
                            onClick = { choose(onHome) },
                        ),
                    )
                    // Discover, unless the user moved it to the rest
                    own.filter { it.second == NavDrawerItem.Discover }.forEach { add(entry(it.first, it.second)) }
                }
            val last =
                (favorites + others.filter { it.second != NavDrawerItem.Discover || it in rest }).map { entry(it.first, it.second) } +
                    listOfNotNull(
                        togetherGroups.takeIf { it.isNotEmpty() }?.let { groups ->
                            MenuEntry(
                                key = "together",
                                icon = R.drawable.personal_ic_together,
                                label = stringResource(R.string.personal_together),
                                subtitle = groups.size.toString(),
                                current = destination == Destination.Together,
                                onClick = { choose(onTogether) },
                            )
                        },
                    )
            val settings =
                listOf(
                    MenuEntry(
                        key = "settings",
                        icon = R.drawable.personal_ic_menu_settings,
                        label = stringResource(R.string.settings),
                        onClick = { choose(onSettings) },
                    ),
                )
            val profile =
                MenuEntry(
                    key = PROFILE,
                    label = userName,
                    icon = R.drawable.personal_ic_person,
                    picture = userPicture,
                    onClick = { choose(onProfile) },
                )
            val groups =
                listOf(
                    MenuGroup(PROFILE, listOf(profile)),
                    MenuGroup("main", first),
                    MenuGroup("libraries", libraries.map { entry(it.first, it.second) }),
                    // Favorites & what the user put aside
                    MenuGroup("more", last),
                    // Alone, at the foot of the screen
                    MenuGroup(SETTINGS_GROUP, settings),
                )
            shownLast[0] = MenuContent(groups)
        }
        MainMenuPanel(
            open = menu.isOpen,
            content = shownLast[0],
            onDismiss = menu::close,
            onClose = menu::close,
        )
    }
}
