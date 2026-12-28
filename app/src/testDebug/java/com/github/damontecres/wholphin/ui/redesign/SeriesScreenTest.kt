package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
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
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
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
    private val state = MutableStateFlow(SeriesPageState())

    /** The open confirmation: its text, cancel and confirm */
    private var asked: Triple<String, () -> Unit, () -> Unit>? = null

    private fun show(
        discover: DiscoverItem? = null,
        people: List<Person> = emptyList(),
        ofSeason: List<Person> = emptyList(),
    ) {
        state.value =
            SeriesPageState(
                loading = DataLoadingState.Success(series),
                seasons = listOf(season),
                episodes = listOf(episode),
                episodesSeason = season.id,
                entry = SeriesEntry(1, 0, focus = false),
                canDelete = true,
                seriesPeople = CastContent.Loaded(people),
                seasonPeople = PeopleOf(season.id, CastContent.Loaded(ofSeason)),
                discoverSeries = discover,
            )
        viewModel =
            mockk(relaxed = true) {
                every { this@mockk.state } returns this@SeriesScreenTest.state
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

    private fun people(
        count: Int,
        name: String = "Attore",
    ) = List(count) { Person(uuid("$name $it"), "$name $it", "Parte $it", PersonKind.ACTOR, null, false) }

    private fun pressInDialog(key: Key) {
        composeTestRule.onNode(isFocused() and hasAnyAncestor(isDialog())).performKeyInput { pressKey(key) }
        settle()
    }

    @Test
    fun theCastOfTheSeasonIsInMoreAndHasRoomForFive() {
        show(people = people(2, "Serie"), ofSeason = people(12))
        key("control_more")
        val cast = string(R.string.personal_cast)
        composeTestRule.onNode(hasText(cast) and isFocused()).assertExists()
        click(cast)
        assert(shown("Cast · Stagione 1"))
        repeat(5) { composeTestRule.onNodeWithTag("cast_$it").assertIsDisplayed() }
        // It stops at both ends
        pressInDialog(Key.DirectionUp)
        composeTestRule.onNodeWithTag("cast_0").assertIsFocused()
        repeat(12) { pressInDialog(Key.DirectionDown) }
        composeTestRule.onNodeWithTag("cast_11").assertIsFocused()
        key("cast_11")
        verify { viewModel.navigateTo(Destination.MediaItem(uuid("Attore 11"), BaseItemKind.PERSON)) }
    }

    @Test
    fun withoutPeopleOfTheSeasonTheSeriesAndWithoutAnyAMessage() {
        show(people = people(1, "Serie"))
        key("control_more")
        click(string(R.string.personal_cast))
        assert(shown(string(R.string.personal_cast_series)))
        assert(shown("Serie 0"))
        state.value = state.value.copy(seriesPeople = CastContent.Loaded(emptyList()))
        settle()
        assert(shown(string(R.string.personal_cast_none)))
    }

    @Test
    fun theCastOfTheEpisodeArrivesInItsPanelAndBackGoesToItsMenu() {
        show(ofSeason = people(2))
        // Of another episode: never shown
        state.value = state.value.copy(episodePeople = PeopleOf(uuid("altro"), CastContent.Loaded(people(1, "Altro"))))
        composeTestRule.onNodeWithTag("episode_0").requestFocus()
        settle()
        longClick("episode_0")
        verify { viewModel.askEpisodePeople(episode.id) }
        val cast = string(R.string.personal_cast)
        composeTestRule.onNode(hasText(cast) and isFocused()).assertExists()
        click(cast)
        composeTestRule.onNodeWithTag("cast_message").assertIsFocused()
        assert(!shown("Altro 0") && !shown("Attore 0"))
        state.value = state.value.copy(episodePeople = PeopleOf(episode.id, CastContent.Failed))
        settle()
        assert(shown(string(R.string.personal_cast_failed)))
        state.value = state.value.copy(episodePeople = PeopleOf(episode.id, CastContent.Loaded(people(1, "Ospite"))))
        settle()
        assert(shown("Ospite 0"))
        composeTestRule.onNodeWithTag("cast_0").assertIsFocused()

        pressInDialog(Key.Back)
        composeTestRule.onNode(hasText(cast) and isFocused()).assertExists()
        pressInDialog(Key.Back)
        composeTestRule.onNodeWithTag("episode_0").assertIsFocused()
    }

    @Test
    fun goToSeriesIsNotOnItsOwnPage() {
        show()
        for (tag in listOf("episode_0", "season_0")) {
            longClick(tag)
            assert(shown(string(R.string.add_to_playlist)))
            assert(!shown(string(R.string.go_to_series))) { tag }
            pressInDialog(Key.Back)
        }
    }

    @Test
    fun goToSeriesIsEverywhereElse() {
        composeTestRule.setContent {
            WholphinTheme {
                ContextMenuDialog(
                    onDismissRequest = {},
                    contextMenu =
                        ContextMenu.ForBaseItem(
                            fromLongClick = false,
                            item = episode,
                            chosenStreams = null,
                            showGoTo = true,
                            showStreamChoices = false,
                            canDelete = false,
                            canRemoveContinueWatching = false,
                            canRemoveNextUp = false,
                            actions = mockk(relaxed = true),
                        ),
                    getMediaSource = null,
                    preferredSubtitleLanguage = null,
                )
            }
        }
        settle()
        assert(shown(string(R.string.go_to_series)))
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
