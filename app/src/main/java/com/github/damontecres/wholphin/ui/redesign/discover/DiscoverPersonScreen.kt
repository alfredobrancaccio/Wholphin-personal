package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the person page of Discover, the name & the grid of their titles. It
 * mirrors DiscoverPersonPage(): same content & order, the grid is the one of the new libraries
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverPersonViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.library.LibraryGrid
import com.github.damontecres.wholphin.ui.rememberInt
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState

private const val COLUMNS = 6

@Composable
fun DiscoverPersonScreen(
    person: DiscoverItem,
    startIndex: Int,
    modifier: Modifier = Modifier,
    viewModel: DiscoverPersonViewModel =
        hiltViewModel<DiscoverPersonViewModel, DiscoverPersonViewModel.Factory>(
            creationCallback = { it.create(person) },
        ),
) {
    val credits by viewModel.credits.collectAsState()

    when (val state = credits) {
        is DataLoadingState.Error -> {
            ErrorMessage(state.message, state.exception, modifier.focusable())
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            DiscoverLoading(modifier)
        }

        is DataLoadingState.Success<List<DiscoverItem>> -> {
            DiscoverPersonContent(
                name = person.title.orEmpty(),
                titles = state.data,
                startIndex = startIndex,
                onClick = { viewModel.navigationManager.navigateTo(Destination.DiscoveredItem(it)) },
                modifier = modifier,
            )
        }
    }
}

@Composable
internal fun DiscoverPersonContent(
    name: String,
    titles: List<DiscoverItem>,
    startIndex: Int,
    onClick: (DiscoverItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var position by rememberInt(startIndex)
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Column(modifier.fillMaxSize().padding(horizontal = LocalStartMargin.current)) {
        Text(
            text = name,
            color = PlayerTheme.Content,
            fontSize = RedesignTokens.TitleCompactSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = PlayerTheme.TopPadding, bottom = 8.dp),
        )
        if (titles.isEmpty()) {
            Box(Modifier.fillMaxSize().focusRequester(focusRequester).focusable(), Alignment.Center) {
                Text(text = stringResource(R.string.no_results), color = PlayerTheme.Content, fontSize = PlayerTheme.TitleSize)
            }
        } else {
            LibraryGrid(
                items = titles,
                columns = COLUMNS,
                spacing = 16.dp,
                aspectRatio = AspectRatios.TALL,
                onClickItem = { _, item -> onClick(item) },
                onLongClickItem = { _, _ -> },
                onClickPlay = { _, _ -> },
                letterPosition = { 0 },
                focusRequester = focusRequester,
                showLetters = false,
                initialPosition = position,
                onPosition = { _, index -> position = index },
            ) { card, cell ->
                card.item?.let { item ->
                    DiscoverCard(
                        item = item,
                        width = cell.width,
                        height = cell.height,
                        onClick = card.onClick,
                        onLongClick = card.onLongClick,
                        modifier = card.mod.testTag("card_person_${card.index}"),
                    )
                }
            }
        }
    }
}
