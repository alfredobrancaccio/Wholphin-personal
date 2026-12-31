package com.github.damontecres.wholphin.ui.redesign

import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.unmockkAll
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

/** Which season & episode the new series page opens on, and where it goes afterwards */
@OptIn(ExperimentalCoroutinesApi::class)
class SeriesPageViewModelTest {
    private val fixture = SeriesFixture()
    private val failing get() = fixture.failing
    private var next
        get() = fixture.next
        set(value) {
            fixture.next = value
        }

    private fun uuid(name: String) = fixture.uuid(name)

    private fun episodes(season: Int) = fixture.episodes(season)

    private fun viewModel(initial: SeasonEpisodeIds?) = fixture.viewModel(initial)

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        WholphinDispatchers.IO = UnconfinedTestDispatcher()
        fixture.setup()
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
        WholphinDispatchers.IO = Dispatchers.IO
    }

    private fun SeriesPageViewModel.shown() = state.value.run { Triple(season, entry!!.episode, entry!!.focus) }

    @Test
    fun fromTheSeriesTheNextEpisodesSeason() {
        val viewModel = viewModel(null)
        assertEquals(Triple(1, 1, false), viewModel.shown())
        assertEquals(
            next.id,
            viewModel.state.value.nextUp
                ?.id,
        )
    }

    @Test
    fun fromAnEpisodeThatEpisode() {
        val viewModel = viewModel(SeasonEpisodeIds(uuid("S1"), 1, uuid("S1E3"), 3))
        assertEquals(Triple(0, 2, true), viewModel.shown())
    }

    @Test
    fun anEpisodeOfALaterSeasonWithNumbersMissing() {
        fixture.numbers = listOf(2, 5, 9)
        val viewModel = viewModel(SeasonEpisodeIds(uuid("S2"), 2, uuid("S2E5"), 5))
        assertEquals(Triple(1, 1, true), viewModel.shown())
    }

    @Test
    fun fromASeasonItsFirstUnwatchedEpisode() {
        val viewModel = viewModel(SeasonEpisodeIds(uuid("S2"), 2, null, null))
        assertEquals(Triple(1, 1, true), viewModel.shown())
    }

    @Test
    fun aSeasonBesideIsReadyAndStartsFromItsFirstUnwatched() {
        val viewModel = viewModel(null)
        // Asked ahead, once the focus was on the season beside
        viewModel.onSeasonRested(1)
        assertEquals(listOf("S2", "S1"), fixture.asked)
        viewModel.selectSeason(0)
        assertEquals(Triple(0, 1, false), viewModel.shown())
        assertEquals(uuid("S1"), viewModel.state.value.episodesSeason)
        assertEquals(false, viewModel.state.value.episodesLoading)
        assertEquals(2, fixture.asked.size)
    }

    @Test
    fun aSeasonNotReadyWaitsForTheFocusToRest() {
        fixture.seasonCount = 4
        val viewModel = viewModel(null)
        fixture.asked.clear()
        viewModel.selectSeason(3)
        // Empty places, never the episodes of the season before
        assertEquals(true, viewModel.state.value.episodesLoading)
        assertEquals(EpisodePlaces, viewModel.state.value.episodes)
        assertEquals(uuid("S4"), viewModel.state.value.episodesSeason)
        assertEquals(emptyList<String>(), fixture.asked)
        viewModel.onSeasonRested(3)
        assertEquals("S4", fixture.asked.first())
        assertEquals(false, viewModel.state.value.episodesLoading)
        assertEquals(3, viewModel.state.value.episodes.size)
    }

    @Test
    fun aSeasonsHeartChangesWithoutTheEpisodesBeingAskedAgain() {
        val viewModel = viewModel(null)
        fixture.asked.clear()
        val episodes = viewModel.state.value.episodes
        val entry = viewModel.state.value.entry
        fixture.favorite = uuid("S2")
        viewModel.setFavorite(uuid("S2"), true)
        assertEquals(
            true,
            viewModel.state.value.seasons[1]
                ?.favorite,
        )
        assertEquals(emptyList<String>(), fixture.asked)
        assertSame(episodes, viewModel.state.value.episodes)
        assertSame(entry, viewModel.state.value.entry)
    }

    @Test
    fun aSeasonWhichFailsIsSaidSo() {
        // Before the page, so that it is not already kept from asking ahead
        fixture.failing = uuid("S1")
        val viewModel = viewModel(null)
        viewModel.selectSeason(0)
        viewModel.onSeasonRested(0)
        assertEquals(true, viewModel.state.value.episodesFailed)
        assertEquals(0, viewModel.state.value.episodes.size)
        // Choosing it again tries again
        fixture.failing = null
        viewModel.selectSeason(0)
        viewModel.onSeasonRested(0)
        assertEquals(false, viewModel.state.value.episodesFailed)
        assertEquals(3, viewModel.state.value.episodes.size)
    }

    @Test
    fun thePageIsShownBeforeSeasonsAndNextEpisode() {
        val seasons = CompletableDeferred<Unit>()
        val nextUp = CompletableDeferred<Unit>()
        fixture.seasonsGate = seasons
        fixture.nextGate = nextUp
        val viewModel = viewModel(null)
        assertEquals(
            uuid("series"),
            viewModel.state.value.series
                ?.id,
        )
        assertEquals(true, viewModel.state.value.episodesLoading)
        assertNull(viewModel.state.value.nextUp)
        assertNull(viewModel.state.value.entry)
        // Each arrives on its own
        nextUp.complete(Unit)
        assertEquals(
            next.id,
            viewModel.state.value.nextUp
                ?.id,
        )
        seasons.complete(Unit)
        assertEquals(Triple(1, 1, false), viewModel.shown())
    }

    private fun PeopleOf?.names(name: String) = (of(uuid(name)) as? CastContent.Loaded)?.people?.map { it.name }

    @Test
    fun changingSeasonQuicklyShowsOnlyTheCastOfTheLastOne() {
        val gates = List(3) { CompletableDeferred<Unit>() }
        fixture.peopleGate = gates[0]
        val viewModel = viewModel(null)
        fixture.peopleGate = gates[1]
        viewModel.selectSeason(0)
        // The focus went to "More" before resting on the season
        viewModel.askSeasonPeople()
        assertEquals(
            CastContent.Loading,
            viewModel.state.value.seasonPeople
                .of(uuid("S1")),
        )
        fixture.peopleGate = gates[2]
        viewModel.selectSeason(1)
        viewModel.askSeasonPeople()
        assertEquals(
            CastContent.Loading,
            viewModel.state.value.seasonPeople
                .of(uuid("S2")),
        )
        // The late answers of the others are not shown
        gates[1].complete(Unit)
        gates[0].complete(Unit)
        assertEquals(
            CastContent.Loading,
            viewModel.state.value.seasonPeople
                .of(uuid("S2")),
        )
        gates[2].complete(Unit)
        assertEquals(
            listOf("Cast di S2"),
            viewModel.state.value.seasonPeople
                .names("S2"),
        )
    }

    @Test
    fun theCastOfAnEpisodeIsItsOwnAlsoWithItsMenuOpenedAtOnce() {
        val viewModel = viewModel(null)
        fixture.askedPeople.clear()
        val late = CompletableDeferred<Unit>()
        fixture.peopleGate = late
        viewModel.askEpisodePeople(uuid("S2E1"))
        val next = CompletableDeferred<Unit>()
        fixture.peopleGate = next
        viewModel.askEpisodePeople(uuid("S2E3"))
        // Opening the panel does not ask twice
        viewModel.askEpisodePeople(uuid("S2E3"))
        late.complete(Unit)
        assertEquals(
            CastContent.Loading,
            viewModel.state.value.episodePeople
                .of(uuid("S2E3")),
        )
        next.complete(Unit)
        assertEquals(
            listOf("Cast di S2E3"),
            viewModel.state.value.episodePeople
                .names("S2E3"),
        )
        assertEquals(
            CastContent.Loading,
            viewModel.state.value.episodePeople
                .of(uuid("S2E1")),
        )
        assertEquals(listOf("S2E1", "S2E3"), fixture.askedPeople)

        // Kept, & asked again only after a failure
        fixture.peopleFailing = uuid("S2E2")
        viewModel.askEpisodePeople(uuid("S2E2"))
        assertEquals(
            CastContent.Failed,
            viewModel.state.value.episodePeople
                .of(uuid("S2E2")),
        )
        fixture.peopleFailing = null
        viewModel.askEpisodePeople(uuid("S2E2"))
        assertEquals(
            listOf("Cast di S2E2"),
            viewModel.state.value.episodePeople
                .names("S2E2"),
        )
        fixture.askedPeople.clear()
        viewModel.askEpisodePeople(uuid("S2E3"))
        assertEquals(
            listOf("Cast di S2E3"),
            viewModel.state.value.episodePeople
                .names("S2E3"),
        )
        assertEquals(emptyList<String>(), fixture.askedPeople)
    }

    @Test
    fun comingBackFollowsTheNextEpisode() {
        val viewModel = viewModel(null)
        val before = viewModel.state.value.entry
        // The page being shown the first time, then coming back with nothing new
        viewModel.resume(onEpisode = false)
        viewModel.resume(onEpisode = true)
        assertEquals(before, viewModel.state.value.entry)
        next = episodes(2)[2]
        viewModel.resume(onEpisode = true)
        assertEquals(Triple(1, 2, true), viewModel.shown())
        // Even in another season
        next = episodes(1)[1]
        viewModel.resume(onEpisode = true)
        assertEquals(Triple(0, 1, true), viewModel.shown())
        // With the focus elsewhere nothing moves
        val entry = viewModel.state.value.entry
        next = episodes(2)[0]
        viewModel.resume(onEpisode = false)
        assertEquals(entry, viewModel.state.value.entry)
        assertEquals(
            next.id,
            viewModel.state.value.nextUp
                ?.id,
        )
    }

    @Test
    fun withoutNextEpisodeNothingBreaks() {
        fixture.empty = true
        val viewModel = viewModel(null)
        assertEquals(0, viewModel.state.value.episodes.size)
        assertNull(viewModel.state.value.chosenStreams)
    }
}
