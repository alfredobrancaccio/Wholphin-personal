package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the data & dialogs of the new search page. It mirrors SearchPage(),
 * which stays the page used while "New interface" is off: check it when upstream changes it
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.rememberContextMenu
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.detail.livetv.ProgramDialog
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.search.SearchPage
import com.github.damontecres.wholphin.ui.search.SearchResult
import com.github.damontecres.wholphin.ui.search.SearchViewModel
import com.github.damontecres.wholphin.ui.showToast
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID

/** As in SearchPage: how long after the last letter the search starts */
internal const val TYPING_MS = 750L

private fun SearchResult?.indexOfItem(id: UUID): Int = (this as? SearchResult.Success)?.items?.indexOfFirst { it?.id == id } ?: -1

private val programTypes = setOf(BaseItemKind.TV_PROGRAM, BaseItemKind.PROGRAM, BaseItemKind.LIVE_TV_PROGRAM)

/** The search, the new or the old page */
@Composable
fun SearchRoute(
    initialQuery: String,
    userPreferences: UserPreferences,
    modifier: Modifier = Modifier,
) {
    if (userPreferences.appPreferences.interfacePreferences.newInterface) {
        SearchScreen(initialQuery, userPreferences, modifier)
    } else {
        SearchPage(initialQuery = initialQuery, userPreferences = userPreferences, modifier = modifier)
    }
}

@Composable
fun SearchScreen(
    initialQuery: String,
    userPreferences: UserPreferences,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
    seriesViewModel: SearchSeriesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val programState by viewModel.programDialogState.collectAsStateWithLifecycle()
    val seerrActive by viewModel.seerrActive.collectAsStateWithLifecycle()
    // Start with the current preferences, then collect the changes made from the options
    val preferences by viewModel.userPreferencesService.flow.collectAsStateWithLifecycle(userPreferences)
    val search = preferences.appPreferences.interfacePreferences.searchPreferences
    val combined by rememberUpdatedState(search.combinedSearchResults)

    val query = rememberSaveable { mutableStateOf(initialQuery) }
    val blank by remember { derivedStateOf { query.value.isBlank() } }
    var searches by rememberSaveable { mutableIntStateOf(0) }
    var showProgram by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        snapshotFlow { query.value to combined }.collectLatest { (text, together) ->
            delay(TYPING_MS)
            viewModel.search(text, together)
        }
    }

    fun searchNow(text: String) {
        searches++
        viewModel.search(text, combined)
    }

    LifecycleResumeEffect(Unit) {
        onPauseOrDispose { viewModel.voiceInputManager.stopListening() }
    }

    val resolver = seriesViewModel.resolver
    // Read here, so that the body is made again when a result changes
    val results = state.results.toMap()
    val toResolve = seriesToResolve(search.combinedSearchResults, results, state.combinedResults)
    LaunchedEffect(toResolve) { resolver.resolve(toResolve) }

    val discoverOn = seerrActive && state.discoverEnabled
    val body =
        if (blank) {
            SearchBody()
        } else {
            searchBody(
                combined = search.combinedSearchResults,
                included = state.includedSearchableTypes,
                results = results,
                combinedResults = state.combinedResults,
                discover = state.seerrResults.takeIf { discoverOn },
                series = resolver.series,
                removed = resolver.removed,
            )
        }

    val menuProvider = remember(viewModel, seriesViewModel) { seriesViewModel.menuProvider(viewModel) }
    val contextMenu = rememberContextMenu(userPreferences, menuProvider)

    val actions =
        remember(viewModel) {
            SearchActions(
                onQueryChange = { query.value = it },
                onSearch = { searchNow(query.value) },
                onClickItem = { _, _, entry ->
                    if (entry.item.type in programTypes) {
                        viewModel.fetchProgramForDialog(entry.item.id)
                        showProgram = true
                    } else {
                        viewModel.navigationManager.navigateTo(entry.destination())
                    }
                },
                onLongClickItem = { row, _, entry ->
                    // Where the view model finds the item, to read it again after a change
                    val included = viewModel.state.value.includedSearchableTypes
                    val rowType =
                        if (entry.item.type == BaseItemKind.EPISODE) BaseItemKind.EPISODE else row
                    val source =
                        if (rowType == null) {
                            viewModel.state.value.combinedResults
                        } else {
                            viewModel.state.value.results[rowType]
                        }
                    val index = source.indexOfItem(entry.item.id)
                    viewModel.position.value = RowColumn(included.indexOf(rowType), index)
                    contextMenu.showContextMenu(index, entry.item)
                },
                onPlay = { viewModel.navigationManager.navigateTo(Destination.Playback(it.playTarget)) },
                onClickDiscover = { item ->
                    val type = item.type.baseItemKind
                    viewModel.navigationManager.navigateTo(
                        if (item.jellyfinItemId != null && type != null) {
                            Destination.MediaItem(itemId = item.jellyfinItemId, type = type)
                        } else {
                            Destination.DiscoveredItem(item)
                        },
                    )
                },
            )
        }

    val options =
        SearchOptions(
            combined = search.combinedSearchResults,
            voiceKey = search.showVoiceSearchButton,
            types = state.possibleSearchableTypes.map { it to (it !in state.excludedSearchableTypes) },
            discover = state.discoverEnabled.takeIf { seerrActive },
        )
    val optionsActions =
        remember(viewModel) {
            SearchOptionsActions(
                onCombined = viewModel::setCombinedResults,
                onVoiceKey = viewModel::setVoiceSearchButtonVisible,
                onType = viewModel::onClickExcludeSearchableType,
                onDiscover = viewModel::onClickExcludeDiscover,
            )
        }

    CompositionLocalProvider(
        // The menu already leaves the page's margin at the start: only the room for the outline
        LocalStartMargin provides PageInset,
        LocalContextMenuAsPanel provides true,
    ) {
        SearchContent(
            query = query,
            searches = searches,
            body = body,
            options = options,
            optionsActions = optionsActions,
            actions = actions,
            modifier = modifier,
            voiceKey =
                if (viewModel.voiceInputManager.isAvailable) {
                    { keyModifier ->
                        VoiceKey(
                            voice = viewModel.voiceInputManager,
                            onResult = {
                                query.value = it
                                searchNow(it)
                            },
                            modifier = keyModifier,
                        )
                    }
                } else {
                    null
                },
        )
        contextMenu.Compose()
    }

    if (showProgram) {
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        ProgramDialog(
            state = programState.loading,
            canRecord = true,
            onDismissRequest = { showProgram = false },
            onWatch = {
                showProgram = false
                val channelId = it.data.channelId
                if (channelId != null) {
                    viewModel.navigationManager.navigateTo(Destination.Playback(itemId = channelId, positionMs = 0L))
                } else {
                    scope.launch { showToast(context, "Program has no channel ID") }
                }
            },
            onRecord = { item, series ->
                showProgram = false
                viewModel.record(item.id, series)
            },
            onCancelRecord = { item, series ->
                showProgram = false
                viewModel.cancelRecording(series, if (series) item.data.seriesTimerId else item.data.timerId)
            },
        )
    }
}
