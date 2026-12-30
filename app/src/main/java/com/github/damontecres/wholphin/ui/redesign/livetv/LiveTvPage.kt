package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: the live TV page: the header of the libraries over the guide, the scheduled recordings & the folders of the recordings. Tabs, the remembered one & the data are the app's
 */

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.liveTvPreferences
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.components.TabViewModel
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.data.VideoSortOptions
import com.github.damontecres.wholphin.ui.detail.LiveTvCollectionViewModel
import com.github.damontecres.wholphin.ui.detail.TabId
import com.github.damontecres.wholphin.ui.detail.livetv.DvrScheduleViewModel
import com.github.damontecres.wholphin.ui.detail.livetv.LiveTvViewModel
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.redesign.TakesFocus
import com.github.damontecres.wholphin.ui.redesign.library.HeaderTop
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.library.LibraryFocus
import com.github.damontecres.wholphin.ui.redesign.library.LibraryModel
import com.github.damontecres.wholphin.ui.redesign.library.LibraryPageViewModel
import com.github.damontecres.wholphin.ui.redesign.library.LibraryScaffold
import com.github.damontecres.wholphin.ui.redesign.library.LibraryTabRow
import com.github.damontecres.wholphin.ui.redesign.library.PanelGap
import com.github.damontecres.wholphin.ui.redesign.library.PanelWindow
import com.github.damontecres.wholphin.ui.redesign.library.SecondLine
import com.github.damontecres.wholphin.ui.redesign.library.folderModel
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import java.util.UUID

private const val GUIDE_TAB = 0
private const val SCHEDULED_TAB = 1

/** Where the panel of a key opens: under the second line of the header */
private val PanelTop = HeaderTop + SecondLine + PlayerKeyHeight + PanelGap

@Composable
fun LiveTvPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: LiveTvCollectionViewModel = hiltViewModel(),
    page: LibraryPageViewModel =
        hiltViewModel<LibraryPageViewModel, LibraryPageViewModel.Factory>(
            key = "page_${destination.itemId}",
            creationCallback = { it.create(destination.itemId) },
        ),
) {
    val state by viewModel.state.collectAsState()
    val name by page.name.collectAsState()
    when (val st = state.folders) {
        is DataLoadingState.Error -> {
            TakesFocus { ErrorMessage(st, modifier.then(it)) }
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        is DataLoadingState.Success<List<TabId>> -> {
            val folders = st.data
            val tabs =
                remember(folders) {
                    listOf(
                        TabDetails(R.string.tv_guide),
                        TabDetails(R.string.personal_livetv_scheduled),
                    ) + folders.map { TabDetails(StringStringProvider(it.title)) }
                }
            val itemId = destination.itemId.toString()
            val tabViewModel =
                hiltViewModel<TabViewModel, TabViewModel.Factory>(
                    key = "$itemId-${tabs.size}",
                    creationCallback = { it.create(itemId, tabs.size) },
                )
            val selected by tabViewModel.state.collectAsState()
            val tab = tabs.getOrNull(selected)
            if (tab == null) {
                LoadingPage(modifier, focusEnabled = false)
                return
            }
            var showHeader by rememberSaveable { mutableStateOf(true) }
            val guide: LiveTvViewModel? = if (selected == GUIDE_TAB) hiltViewModel() else null
            val guideState = guide?.state?.collectAsState()?.value
            val appPreferences =
                guide
                    ?.preferences
                    ?.data
                    ?.collectAsState(preferences.appPreferences)
                    ?.value
            val scope = rememberCoroutineScope()
            val folder = folders.getOrNull(selected - 2)
            val model =
                folder?.let {
                    folderModel(
                        itemId = it.id,
                        initialFilter = CollectionFolderFilter(),
                        recursive = false,
                        sortOptions = VideoSortOptions,
                        playEnabled = false,
                        defaultViewOptions = ViewOptions(),
                        onClickItem = { _, item -> viewModel.navigationManager.navigateTo(item.destination()) },
                    )
                }
            LiveTvScaffold(
                preferences = preferences,
                title = name ?: "Live TV",
                tabs = tabs,
                selected = selected,
                onTab = {
                    showHeader = true
                    tabViewModel.updateSelectedTabIndex(it)
                },
                model = model,
                headerVisible = showHeader,
                channelCount = guideState?.channels?.size?.takeIf { guideState.loading == LoadingState.Success },
                options = appPreferences,
                onOptions = { new -> scope.launchIO { guide?.preferences?.updateData { new } } },
                modifier = modifier,
            ) {
                val content = Modifier.fillMaxSize().focusRequester(tab.contentFocusRequester)
                if (selected == SCHEDULED_TAB) {
                    LaunchedEffect(Unit) { showHeader = true }
                    LiveTvScheduled(emptyFocus = tab.tabFocusRequester, modifier = content)
                } else if (guide != null) {
                    LiveTvGuide(
                        preferences = preferences,
                        onRow = { showHeader = it <= 0 },
                        emptyFocus = tab.tabFocusRequester,
                        viewModel = guide,
                        modifier = content,
                    )
                }
            }
        }
    }
}

/**
 * The header of the page & what is under it
 *
 * @param channelCount beside the name, on the guide
 * @param options the preferences with the options of the guide, null where there is no "Options" key
 */
@Composable
internal fun LiveTvScaffold(
    preferences: UserPreferences,
    title: String,
    tabs: List<TabDetails>,
    selected: Int,
    onTab: (Int) -> Unit,
    model: LibraryModel?,
    headerVisible: Boolean,
    channelCount: Int?,
    options: AppPreferences?,
    onOptions: (AppPreferences) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var panel by rememberSaveable { mutableStateOf(false) }
    var opened by remember { mutableStateOf(false) }
    var keys by remember { mutableStateOf<LibraryFocus?>(null) }
    LaunchedEffect(panel) {
        if (panel) {
            opened = true
        } else if (opened) {
            opened = false
            keys?.let { requestFocusUntilTaken { it.view } }
        }
    }
    val optionsName = stringResource(R.string.personal_livetv_options)
    LibraryScaffold(
        preferences = preferences,
        title = title,
        section = true,
        model = model,
        modifier = modifier,
        tabs = { LibraryTabRow(tabs, selected, onTab) },
        emptyFocus = tabs.getOrNull(selected)?.tabFocusRequester,
        headerVisible = headerVisible,
        ownState =
            channelCount?.let { count ->
                {
                    Text(
                        text = pluralStringResource(R.plurals.personal_livetv_channels, count, count),
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        modifier = Modifier.testTag("channel_count"),
                    )
                }
            },
        ownKeys = { focus ->
            keys = focus
            listOfNotNull(
                ActionKey(
                    icon = R.drawable.personal_ic_settings,
                    label = optionsName,
                    // The name the header knows, to come to it from the tabs
                    testTag = "key_view",
                    modifier = Modifier.focusRequester(focus.view),
                    open = panel,
                    onClick = { panel = true },
                ).takeIf { options != null },
            )
        },
        content = content,
    )
    if (panel && options != null) {
        GuideOptions(options, onOptions) { panel = false }
    }
}

@Suppress("UNCHECKED_CAST")
@Composable
private fun GuideOptions(
    preferences: AppPreferences,
    onChange: (AppPreferences) -> Unit,
    onClose: () -> Unit,
) {
    val left = remember { LeftPress() }
    PanelWindow(
        title = stringResource(R.string.view_options),
        top = PanelTop,
        onBack = onClose,
        onDismissRequest = onClose,
        left = left,
    ) {
        val rows =
            liveTvPreferences.map { preference ->
                val switch = preference as AppSwitchPreference<AppPreferences>
                val value = switch.getter(preferences)
                PanelRow(
                    title = stringResource(switch.title),
                    checked = value,
                    testTag = "option_${switch.title}",
                ) { onChange(switch.setter(preferences, !value)) }
            }
        PanelList(rows)
    }
}

/** The guide of the app's view model */
@Composable
private fun LiveTvGuide(
    preferences: UserPreferences,
    onRow: (Int) -> Unit,
    emptyFocus: FocusRequester,
    viewModel: LiveTvViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val appPreferences by viewModel.preferences.data.collectAsState(preferences.appPreferences)
    val dialog by viewModel.programDialogState.collectAsState()
    val now = rememberNow()
    var showProgram by rememberSaveable { mutableStateOf(false) }
    val noGuide = stringResource(R.string.personal_livetv_no_guide)
    val noChannel = stringResource(R.string.personal_livetv_no_channel)

    // Coming back to the guide, what is on has moved on
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshGuide()
        onPauseOrDispose {}
    }

    fun watch(channel: UUID) = viewModel.navigationManager.navigateTo(Destination.Playback(itemId = channel, positionMs = 0L))

    when (val st = state.loading) {
        is LoadingState.Error -> {
            TakesFocus { ErrorMessage(st, modifier.then(it)) }
        }

        LoadingState.Pending -> {
            LoadingPage(modifier)
        }

        LoadingState.Loading,
        LoadingState.Success,
        -> {
            if (state.channels.isEmpty()) {
                LaunchedEffect(Unit) { requestFocusUntilTaken { emptyFocus } }
                Box(modifier, contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.personal_livetv_no_channels),
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Body,
                    )
                }
            } else {
                GuideContent(
                    state = state,
                    preferences = appPreferences.interfacePreferences.liveTvPreferences,
                    now = now,
                    onRow = onRow,
                    onFocusPosition = viewModel::onFocusChannel,
                    onWatchChannel = ::watch,
                    onProgram = {
                        viewModel.fetchProgramForDialog(it.id)
                        showProgram = true
                    },
                    onNoGuide = { Toast.makeText(context, noGuide, Toast.LENGTH_SHORT).show() },
                    onFavorite = viewModel::toggleFavorite,
                    modifier = modifier,
                )
            }
        }
    }
    if (showProgram) {
        ProgramPanel(
            state = dialog.loading,
            onDismissRequest = { showProgram = false },
            onWatch = {
                showProgram = false
                val channel = it.data.channelId
                if (channel != null) watch(channel) else Toast.makeText(context, noChannel, Toast.LENGTH_LONG).show()
            },
            onRecord = { program, series ->
                viewModel.record(program.id, series)
                showProgram = false
            },
            onCancelRecord = { program, series ->
                viewModel.cancelRecording(series, if (series) program.data.seriesTimerId else program.data.timerId)
                showProgram = false
            },
        )
    }
}

/** The scheduled recordings of the app's view model. A new recording is not asked from here, as in the app */
@Composable
private fun LiveTvScheduled(
    emptyFocus: FocusRequester,
    modifier: Modifier = Modifier,
    viewModel: DvrScheduleViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.init() }
    val state by viewModel.state.collectAsState()
    val now = rememberNow()
    var shown by remember { mutableStateOf<BaseItem?>(null) }
    val noChannel = stringResource(R.string.personal_livetv_no_channel)
    when (val st = state.loading) {
        is LoadingState.Error -> {
            TakesFocus { ErrorMessage(st, modifier.then(it)) }
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            ScheduledContent(
                active = state.active,
                scheduled = state.scheduled,
                now = now.value,
                emptyFocus = emptyFocus,
                onClick = { shown = it },
                modifier = modifier,
            )
        }
    }
    shown?.let { item ->
        ProgramPanel(
            state = DataLoadingState.Success(item),
            onDismissRequest = { shown = null },
            onWatch = {
                shown = null
                val channel = it.data.channelId
                if (channel != null) {
                    viewModel.navigationManager.navigateTo(Destination.Playback(itemId = channel, positionMs = 0L))
                } else {
                    Toast.makeText(context, noChannel, Toast.LENGTH_LONG).show()
                }
            },
            onRecord = null,
            onCancelRecord = { program, series ->
                shown = null
                val timer = if (series) program.data.seriesTimerId else program.data.timerId
                if (timer != null) viewModel.cancelRecording(timer, series)
            },
        )
    }
}
