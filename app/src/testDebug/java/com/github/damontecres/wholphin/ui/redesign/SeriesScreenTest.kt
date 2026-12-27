package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

/** The menus and confirmations of the new series page, and what they ask to its view model */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SeriesScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun uuid(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun item(
        name: String,
        type: BaseItemKind,
    ) = BaseItem(
        BaseItemDto(
            id = uuid(name),
            type = type,
            name = name,
            seriesId = uuid("Le maree").takeIf { type != BaseItemKind.SERIES },
            userData =
                UserItemDataDto(
                    playbackPositionTicks = 0,
                    playCount = 0,
                    isFavorite = false,
                    played = false,
                    key = name,
                    itemId = uuid(name),
                ),
        ),
    )

    private val series = item("Le maree", BaseItemKind.SERIES)
    private val season = item("Stagione 1", BaseItemKind.SEASON)
    private val episode = item("Il molo", BaseItemKind.EPISODE)
    private val found =
        DiscoverItem(7, SeerrItemType.TV, "Le maree", null, null, SeerrAvailability.UNKNOWN, null, null, null, null, null)

    private lateinit var viewModel: SeriesPageViewModel

    /** The open confirmation: its text, cancel and confirm */
    private var asked: Triple<String, () -> Unit, () -> Unit>? = null

    private fun show(
        discover: DiscoverItem? = null,
        people: List<Person> = emptyList(),
    ) {
        val state =
            SeriesPageState(
                loading = DataLoadingState.Success(series),
                seasons = listOf(season),
                episodes = listOf(episode),
                episodesSeason = season.id,
                entry = SeriesEntry(1, 0, focus = false),
                canDelete = true,
                seasonPeople = people,
                discoverSeries = discover,
            )
        viewModel =
            mockk(relaxed = true) {
                every { this@mockk.state } returns MutableStateFlow(state)
                every { seriesId } returns series.id
                every { canDelete(any(), any()) } returns true
                every { serverRepository } returns
                    mockk(relaxed = true) { every { currentUserDtoFlow } returns MutableStateFlow(null) }
            }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    SeriesScreen(
                        preferences = UserPreferences(AppPreferences.getDefaultInstance(), null),
                        seriesId = series.id,
                        initial = null,
                        viewModel = viewModel,
                        playlists = {},
                        collectionRows = NoCollectionRows,
                        confirm = { _, body, onCancel, onConfirm -> asked = Triple(body, onCancel, onConfirm) },
                    )
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private fun string(id: Int) = ApplicationProvider.getApplicationContext<Context>().getString(id)

    /** Dialogs are other windows: their buttons are clicked by their text */
    private fun click(text: String) {
        composeTestRule.onNode(hasText(text) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun key(tag: String) {
        composeTestRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun longClick(tag: String) {
        composeTestRule.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnLongClick)
        settle()
    }

    @Test
    fun watchingTheWholeSeriesAsksFirst() {
        show()
        key("control_watched")
        verify(exactly = 0) { viewModel.setWatched(any(), any()) }
        assertEquals(string(R.string.mark_entire_series_as_played), asked!!.first)
        asked!!.second()
        settle()
        verify(exactly = 0) { viewModel.setWatched(any(), any()) }
        key("control_watched")
        asked!!.third()
        settle()
        verify(exactly = 1) { viewModel.setWatched(series.id, true) }
    }

    @Test
    fun moreOfTheSeriesDeletesAfterConfirming() {
        show(found)
        key("control_more")
        assert(shown(string(R.string.personal_go_to_discover)))
        click(string(R.string.delete))
        verify(exactly = 0) { viewModel.deleteItem(any()) }
        click(string(R.string.confirm))
        verify(exactly = 1) { viewModel.deleteItem(series) }
    }

    @Test
    fun goToDiscover() {
        show(found)
        key("control_more")
        click(string(R.string.personal_go_to_discover))
        verify { viewModel.navigateTo(Destination.DiscoveredItem(found)) }
    }

    @Test
    fun withoutSeerrThereIsNoDiscoverEntry() {
        show()
        key("control_more")
        assert(!shown(string(R.string.personal_go_to_discover)))
    }

    @Test
    fun theCastIsInMore() {
        show(people = listOf(Person(uuid("Ada Riva"), "Ada Riva", "Cartografa", PersonKind.ACTOR, null, false)))
        key("control_more")
        val cast = string(R.string.personal_cast)
        composeTestRule.onNode(hasText(cast) and isFocused()).assertExists()
        click(cast)
        assert(shown("Cartografa"))
        key("cast_0")
        verify { viewModel.navigateTo(Destination.MediaItem(uuid("Ada Riva"), BaseItemKind.PERSON)) }
    }

    @Test
    fun withoutPeopleThereIsNoCast() {
        show()
        key("control_more")
        assert(!shown(string(R.string.personal_cast)))
    }

    @Test
    fun theSeasonMenu() {
        show()
        longClick("season_0")
        listOf(R.string.play, R.string.shuffle, R.string.mark_watched, R.string.add_to_playlist, R.string.add_favorite, R.string.delete)
            .forEach { assert(shown(string(it))) { "Missing ${string(it)}" } }
        click(string(R.string.mark_watched))
        verify { viewModel.setWatched(season.id, true) }
    }

    @Test
    fun theEpisodeMenu() {
        show()
        longClick("episode_0")
        listOf(R.string.play, R.string.add_to_playlist, R.string.delete, R.string.mark_watched, R.string.play_with)
            .forEach { assert(shown(string(it))) { "Missing ${string(it)}" } }
        // Without a file there is no information entry: the plot is reached from its own one
        assert(shown(string(R.string.personal_plot_and_info)))
        click(string(R.string.mark_watched))
        verify { viewModel.setWatched(episode.id, true) }
    }

    @Test
    fun theKeyOfRemotePlaysAnEpisode() {
        show()
        repeat(2) {
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
            settle()
        }
        composeTestRule.onRoot().performKeyInput { pressKey(Key.MediaPlay) }
        settle()
        assertEquals(Unit, verify { viewModel.play(episode) })
    }
}
