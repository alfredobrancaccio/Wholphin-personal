package com.github.damontecres.wholphin.ui.redesign.person

/*
 * Wholphin-Personal redesign: the data & dialog of the new person page. It mirrors PersonPage() in
 * PersonPage.kt, which stays the page used while "New interface" is off
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.detail.PersonPage
import com.github.damontecres.wholphin.ui.detail.PersonViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import com.github.damontecres.wholphin.util.DataLoadingState
import org.jellyfin.sdk.model.api.ImageType

/** The page of a person, the new or the old one */
@Composable
fun PersonRoute(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
) {
    if (NEW_INTERFACE) {
        PersonScreen(preferences, destination, modifier)
    } else {
        PersonPage(preferences, destination, modifier)
    }
}

@Composable
fun PersonScreen(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: PersonViewModel =
        hiltViewModel<PersonViewModel, PersonViewModel.Factory>(
            creationCallback = { it.create(destination.itemId) },
        ),
    seriesViewModel: PersonSeriesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val loading = state.person) {
        is DataLoadingState.Error -> {
            ErrorMessage(loading, modifier)
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        is DataLoadingState.Success<BaseItem> -> {
            val person = loading.data
            var showOverview by remember { mutableStateOf(false) }
            val name = remember(person) { person.name ?: person.id.toString() }
            val imageUrlService = LocalImageUrlService.current
            val height = with(LocalDensity.current) { PersonPhotoHeight.roundToPx() }
            val imageUrl =
                remember(person.id, person.data.imageTags, height) {
                    person.data.imageTags?.get(ImageType.PRIMARY)?.let {
                        imageUrlService.getItemImageUrl(
                            itemId = person.id,
                            imageType = ImageType.PRIMARY,
                            tag = it,
                            fillHeight = height,
                        )
                    }
                }
            LaunchedEffect(state.series, state.episodes) {
                seriesViewModel.series.load(state.series, state.episodes)
            }
            // Of the title with the focus, otherwise the colors of the photo. Here, so that coming back asks for it again
            var told by remember { mutableStateOf<Told?>(null) }
            var known by remember { mutableStateOf(false) }
            LaunchedEffect(person.id, imageUrl, told?.key, known) {
                if (!known) return@LaunchedEffect
                val backdrop = seriesViewModel.backdrop
                when (val title = told) {
                    is Told.Item -> backdrop.submit(title.item)
                    is Told.Discover -> backdrop.submit(title.item)
                    null -> backdrop.submitColors(person.id.toString(), imageUrl)
                }
            }
            val maxItems = preferences.appPreferences.homePagePreferences.maxItemsPerRow
            val discovered = remember(state.discovered, maxItems) { state.discovered.take(maxItems) }
            // The menu already leaves the page's margin at the start: only the room for the outline
            PersonContent(
                person =
                    PersonInfo(
                        name = name,
                        overview = person.data.overview,
                        imageUrl = imageUrl,
                        birthDate = person.data.premiereDate?.toLocalDate(),
                        deathDate = person.data.endDate?.toLocalDate(),
                        birthPlace = person.data.productionLocations?.firstOrNull(),
                        favorite = person.favorite,
                    ),
                movies = state.movies,
                series = seriesViewModel.series.state,
                discovered = discovered,
                viewMore = state.discovered.size > discovered.size,
                showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                actions =
                    PersonActions(
                        onShowOverview = { showOverview = true },
                        onFavorite = { viewModel.setFavorite(!person.favorite) },
                        onClickItem = { viewModel.navigationManager.navigateTo(it.destination()) },
                        onClickSeries = { viewModel.navigationManager.navigateTo(it.destination()) },
                        onClickDiscover = { viewModel.navigationManager.navigateTo(it.destination) },
                        onTold = {
                            told = it
                            known = true
                        },
                        onClickViewMore = {
                            state.discoverPerson?.let {
                                viewModel.navigationManager.navigateTo(Destination.DiscoveredItem(it, maxItems))
                            }
                        },
                    ),
                modifier = modifier,
            )
            if (showOverview) {
                ItemDetailsDialog(
                    info =
                        ItemDetailsDialogInfo(
                            title = name,
                            overview = person.data.overview,
                            genres = listOf(),
                            files = listOf(),
                        ),
                    showFilePath = false,
                    onDismissRequest = { showOverview = false },
                )
            }
        }
    }
}
