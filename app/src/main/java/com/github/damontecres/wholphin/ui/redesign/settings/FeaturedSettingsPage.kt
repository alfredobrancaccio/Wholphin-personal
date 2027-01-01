package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: which titles the top of the Home shows. The filters belong to the user
 * & the server; whether to show the titles is the setting of always
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.datastore.core.DataStore
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.AudioLanguageFilter
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.SubtitleLanguageFilter
import com.github.damontecres.wholphin.preferences.AppClickablePreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.services.languageOptions
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.preferences.ConditionalPreferences
import com.github.damontecres.wholphin.ui.preferences.PreferenceGroup
import com.github.damontecres.wholphin.ui.redesign.HomeFeaturedPreference
import com.github.damontecres.wholphin.ui.redesign.home.BackdropQuality
import com.github.damontecres.wholphin.ui.redesign.home.FEATURED_NEVER
import com.github.damontecres.wholphin.ui.redesign.home.FILTERED_TIMEOUT_MS
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedDistribution
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedFilters
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedOrder
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedQuality
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedRefresh
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedTitles
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedType
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedVisits
import com.github.damontecres.wholphin.util.ExceptionHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** After the last change, before asking whether any title is left */
private const val CHECK_AFTER_MS = 700L

/** How long the end of a new draw is said */
private const val REDRAW_SAID_MS = 4000L

/** "Change titles now" */
enum class Redraw { IDLE, WORKING, DONE, FAILED }

@HiltViewModel
class FeaturedSettingsViewModel
    @Inject
    constructor(
        private val titles: FeaturedTitles,
        private val visits: FeaturedVisits,
        val preferenceDataStore: DataStore<AppPreferences>,
    ) : ViewModel() {
        private val _filters = MutableStateFlow<FeaturedFilters?>(null)

        /** Null until they are read */
        val filters: StateFlow<FeaturedFilters?> = _filters

        /** Those of films & series */
        val libraries: StateFlow<List<Library>> =
            titles.libraries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

        private val saving = Mutex()

        private val _genres = MutableStateFlow<Map<UUID, String>?>(null)

        /** Null until the server answers, empty if it has none or does not */
        val genres: StateFlow<Map<UUID, String>?> = _genres

        private val _nothingFound = MutableStateFlow(false)

        /** No title has what the filters ask */
        val nothingFound: StateFlow<Boolean> = _nothingFound

        private val _qualities = MutableStateFlow<List<FeaturedQuality>?>(null)

        /** Those of the films of the chosen libraries, null until the server answers */
        val qualities: StateFlow<List<FeaturedQuality>?> = _qualities

        private val _years = MutableStateFlow<Set<Int>?>(null)

        /** Those with titles in the chosen libraries, null if the server does not say */
        val years: StateFlow<Set<Int>?> = _years

        private val _audio = MutableStateFlow<List<FilterValueOption>>(emptyList())

        /** The languages of the chosen libraries, empty until the server answers or if it has none */
        val audio: StateFlow<List<FilterValueOption>> = _audio

        private val _subtitles = MutableStateFlow<List<FilterValueOption>>(emptyList())
        val subtitles: StateFlow<List<FilterValueOption>> = _subtitles

        private val _ratings = MutableStateFlow<List<String>>(emptyList())

        /** The age classifications of the chosen libraries & type */
        val ratings: StateFlow<List<String>> = _ratings

        private val asked = MutableStateFlow<FeaturedFilters?>(null)
        private val _count = MutableStateFlow<Pair<Int, Int>?>(null)

        /** Titles left & titles there are, for the value being chosen. Null if not known */
        val count: StateFlow<Pair<Int, Int>?> = _count

        /** Counts the titles of [filters] once they stop changing, null to stop */
        fun countFor(filters: FeaturedFilters?) {
            // The size of the images is checked only later: a number without it would be wrong
            asked.value = filters?.takeIf { it.backdrop == BackdropQuality.ANY }
        }

        init {
            viewModelScope.launchIO { _filters.value = titles.filters.first() }
            viewModelScope.launchIO {
                // Asked again if the libraries, or what they have, change
                combine(_filters.filterNotNull().map { it.libraries }.distinctUntilChanged(), libraries, ::Pair)
                    .collectLatest { (chosen, _) ->
                        _qualities.value = orNull("qualities") { titles.qualities(chosen) }
                    }
            }
            viewModelScope.launchIO {
                combine(
                    _filters.filterNotNull().map { it.libraries to it.type }.distinctUntilChanged(),
                    libraries,
                    ::Pair,
                ).collectLatest { (chosen, _) ->
                    _ratings.value = orNull("ratings") { titles.ratings(chosen.first, chosen.second) }.orEmpty()
                    _audio.value =
                        orNull("audio languages") { titles.languages(AudioLanguageFilter, chosen.first, chosen.second) }.orEmpty()
                    _subtitles.value =
                        orNull("subtitle languages") {
                            titles.languages(SubtitleLanguageFilter, chosen.first, chosen.second)
                        }.orEmpty()
                }
            }
            viewModelScope.launchIO {
                combine(
                    _filters.filterNotNull().map { it.libraries to it.type }.distinctUntilChanged(),
                    libraries,
                    ::Pair,
                ).collectLatest { (chosen, _) ->
                    _years.value = null
                    _years.value = orNull("years") { titles.years(chosen.first, chosen.second) }
                }
            }
            viewModelScope.launchIO {
                asked.collectLatest { filters ->
                    _count.value = null
                    if (filters == null) return@collectLatest
                    delay(CHECK_AFTER_MS)
                    _count.value =
                        orNull("count") {
                            val all =
                                FeaturedFilters(libraries = filters.libraries, type = filters.type, onlyUnwatched = false)
                            titles.count(filters) to titles.count(all)
                        }
                }
            }
            viewModelScope.launchIO {
                _genres.value =
                    orNull("genres") {
                        titles
                            .genres()
                            .toList()
                            .sortedBy { it.second.lowercase() }
                            .toMap()
                    }.orEmpty()
            }
            viewModelScope.launchIO {
                _filters.filterNotNull().map { it.chosen }.distinctUntilChanged().collectLatest { filters ->
                    _nothingFound.value = false
                    // The titles of always need no check
                    if (!filters.asksServer) return@collectLatest
                    delay(CHECK_AFTER_MS)
                    _nothingFound.value =
                        try {
                            titles.find(filters.copy(order = FeaturedOrder.RECENT, count = 1)).isEmpty()
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.w(ex, "Cannot check the featured filters")
                            false
                        }
                }
            }
        }

        private val _redraw = MutableStateFlow(Redraw.IDLE)

        /** What the line which asks for new titles says */
        val redraw: StateFlow<Redraw> = _redraw

        private var redrawing: Job? = null

        /** New titles at once. Another press while it works does nothing */
        fun redraw() {
            val filters = _filters.value?.chosen ?: return
            if (_redraw.value == Redraw.WORKING) return
            _redraw.value = Redraw.WORKING
            redrawing?.cancel()
            redrawing =
                viewModelScope.launchIO {
                    // Also if the page is left meanwhile
                    val done =
                        withContext(NonCancellable) {
                            withTimeoutOrNull(FILTERED_TIMEOUT_MS) {
                                orNull("new titles") { titles.redraw(filters, visits.number.first()) }
                            }
                        }
                    _redraw.value = if (done == null) Redraw.FAILED else Redraw.DONE
                    delay(REDRAW_SAID_MS)
                    _redraw.value = Redraw.IDLE
                }
        }

        /** Null if the server does not answer */
        private suspend fun <T> orNull(
            what: String,
            block: suspend () -> T,
        ): T? =
            try {
                block()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "No featured %s", what)
                null
            }

        /** What the server no longer has is forgotten with the first change */
        fun change(to: (FeaturedFilters) -> FeaturedFilters) {
            val now = _filters.value ?: return
            val new = to(now).existing(libraries.value, genres.value.orEmpty())
            _filters.value = new
            // One at a time: the last choice is the one which stays
            viewModelScope.launchIO { saving.withLock { _filters.value?.let { titles.save(it) } } }
        }
    }

/** Without the libraries & the genres which are gone, unless what there is is not known yet */
internal fun FeaturedFilters.existing(
    known: List<Library>,
    knownGenres: Map<UUID, String>,
): FeaturedFilters {
    val ids = known.map { it.itemId }
    return copy(
        libraries = if (ids.isEmpty()) libraries else libraries.filterTo(mutableSetOf()) { it in ids },
        genres = (if (knownGenres.isEmpty()) genres else genres.filterTo(mutableSetOf()) { it in knownGenres }) - excludedGenres,
        excludedGenres =
            if (knownGenres.isEmpty()) excludedGenres else excludedGenres.filterTo(mutableSetOf()) { it in knownGenres },
    )
}

/** What the page shows */
internal data class FeaturedSettings(
    val shown: Boolean,
    val filters: FeaturedFilters,
    /** Whether there are languages to choose, or some are chosen */
    val audio: Boolean = false,
    val subtitles: Boolean = false,
    /** The same for the age classifications */
    val ages: Boolean = false,
)

private fun line(title: Int) = AppClickablePreference<FeaturedSettings>(title)

private val Show = line(R.string.personal_featured_show)
private val Libraries = line(R.string.personal_featured_libraries)
private val Distribution = line(R.string.personal_featured_distribution)
private val Type = line(R.string.personal_featured_type)
private val Rating = line(R.string.personal_featured_rating)
private val Quality = line(R.string.personal_featured_quality)
private val Genres = line(R.string.genres)
private val Age = line(R.string.official_rating)
private val Backdrop = line(R.string.personal_featured_backdrop)
private val Audio = line(R.string.personal_filter_audio_language)
private val Subtitles = line(R.string.personal_filter_subtitle_language)
private val FromYear = line(R.string.personal_featured_from_year)
private val Unwatched = line(R.string.personal_featured_unwatched)
private val Order = line(R.string.personal_featured_order)
private val Reason = line(R.string.personal_featured_show_reason)
private val Seconds = line(R.string.personal_featured_seconds)
private val ChangeNow = line(R.string.personal_featured_redraw)
private val Refresh = line(R.string.personal_featured_refresh)
private val Count = line(R.string.personal_featured_count)
private val Reset = line(R.string.personal_featured_reset)

private fun group(
    title: Int,
    vararg lines: AppClickablePreference<FeaturedSettings>,
) = PreferenceGroup<FeaturedSettings>(
    title = title,
    preferences = emptyList(),
    conditionalPreferences = listOf(ConditionalPreferences({ it.shown }, lines.toList())),
)

private val groups =
    listOf(
        PreferenceGroup(
            title = R.string.personal_featured_group_general,
            preferences = listOf(Show),
            conditionalPreferences = listOf(ConditionalPreferences({ it.shown }, listOf(Count, Seconds, Reset))),
        ),
        group(R.string.personal_featured_group_source, Libraries, Distribution, Type),
        PreferenceGroup(
            title = R.string.personal_featured_group_filters,
            preferences = emptyList(),
            conditionalPreferences =
                listOf(
                    ConditionalPreferences({ it.shown }, listOf(Quality, Backdrop, Rating, FromYear, Genres)),
                    ConditionalPreferences({ it.shown && it.ages }, listOf(Age)),
                    ConditionalPreferences({ it.shown && it.audio }, listOf(Audio)),
                    ConditionalPreferences({ it.shown && it.subtitles }, listOf(Subtitles)),
                    ConditionalPreferences({ it.shown }, listOf(Unwatched)),
                ),
        ),
        PreferenceGroup(
            title = R.string.personal_featured_order,
            preferences = emptyList(),
            conditionalPreferences =
                listOf(
                    ConditionalPreferences({ it.shown }, listOf(Order)),
                    ConditionalPreferences({ it.shown && it.filters.order in drawnOrders }, listOf(Refresh, ChangeNow)),
                    ConditionalPreferences({ it.shown && it.filters.order == FeaturedOrder.DYNAMIC }, listOf(Reason)),
                ),
        ),
    )

private val ratings = listOf(null, 5, 6, 7, 8, 9)
private val counts = (3..10).toList()

/** "Never" is the top of the wheel */
private val seconds = (5..30).toList() + FEATURED_NEVER

/** Those drawn, which can be drawn again */
private val drawnOrders = setOf(FeaturedOrder.RANDOM, FeaturedOrder.DYNAMIC)

@Composable
fun FeaturedSettingsPage(
    initialPreferences: AppPreferences,
    modifier: Modifier = Modifier,
    viewModel: FeaturedSettingsViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    val preferences = remember { mutableStateOf(initialPreferences) }
    LaunchedEffect(Unit) {
        viewModel.preferenceDataStore.data.collect { preferences.value = it }
    }
    val saved by viewModel.filters.collectAsStateWithLifecycle()
    val libraries by viewModel.libraries.collectAsStateWithLifecycle()
    val answered by viewModel.genres.collectAsStateWithLifecycle()
    val genres = answered.orEmpty()
    val nothingFound by viewModel.nothingFound.collectAsStateWithLifecycle()
    val filters = (saved ?: FeaturedFilters()).existing(libraries, genres)
    val shown = HomeFeaturedPreference.getter(preferences.value)
    var open by remember { mutableStateOf<AppClickablePreference<FeaturedSettings>?>(null) }
    val qualities by viewModel.qualities.collectAsStateWithLifecycle()
    val count by viewModel.count.collectAsStateWithLifecycle()
    val years by viewModel.years.collectAsStateWithLifecycle()

    val audio by viewModel.audio.collectAsStateWithLifecycle()
    val subtitles by viewModel.subtitles.collectAsStateWithLifecycle()
    val redraw by viewModel.redraw.collectAsStateWithLifecycle()
    val ages by viewModel.ratings.collectAsStateWithLifecycle()

    SettingsLayout(
        title = stringResource(R.string.personal_home_featured),
        groups = groups,
        value = {
            val now = saved ?: FeaturedFilters()
            FeaturedSettings(
                shown = HomeFeaturedPreference.getter(preferences.value),
                filters = now,
                audio = audio.isNotEmpty() || now.audioLanguages.isNotEmpty(),
                subtitles = subtitles.isNotEmpty() || now.subtitleLanguages.isNotEmpty(),
                ages = ages.isNotEmpty() || now.ratings.isNotEmpty(),
            )
        },
        modifier = modifier,
        notice = if (nothingFound && shown) stringResource(R.string.personal_featured_nothing) else null,
    ) { preference, rowModifier ->
        val title = stringResource(preference.title)
        when (preference) {
            Show -> {
                SettingRow(
                    title = title,
                    description = stringResource(R.string.personal_featured_show_about),
                    onClick = {
                        scope.launch(ExceptionHandler()) {
                            viewModel.preferenceDataStore.updateData {
                                HomeFeaturedPreference.setter(it, !HomeFeaturedPreference.getter(it))
                            }
                        }
                    },
                    modifier = rowModifier.testTag("featured_show"),
                    trailing = { RowSwitch(shown) },
                )
            }

            Unwatched -> {
                SettingRow(
                    title = title,
                    onClick = { viewModel.change { it.copy(onlyUnwatched = !it.onlyUnwatched) } },
                    modifier = rowModifier.testTag("featured_unwatched"),
                    trailing = { RowSwitch(filters.onlyUnwatched) },
                )
            }

            Reason -> {
                SettingRow(
                    title = title,
                    description = stringResource(R.string.personal_featured_show_reason_about),
                    onClick = { viewModel.change { it.copy(showReason = !it.showReason) } },
                    modifier = rowModifier.testTag("featured_reason"),
                    trailing = { RowSwitch(filters.showReason) },
                )
            }

            Reset -> {
                SettingRow(
                    title = title,
                    onClick = { viewModel.change { FeaturedFilters() } },
                    modifier = rowModifier.testTag("featured_reset"),
                )
            }

            ChangeNow -> {
                SettingRow(
                    title = title,
                    state =
                        when (redraw) {
                            Redraw.IDLE -> null
                            Redraw.WORKING -> stringResource(R.string.personal_featured_redraw_working)
                            Redraw.DONE -> stringResource(R.string.personal_featured_redraw_done)
                            Redraw.FAILED -> stringResource(R.string.personal_featured_redraw_failed)
                        },
                    onClick = { viewModel.redraw() },
                    modifier = rowModifier.testTag("featured_redraw"),
                )
            }

            Seconds -> {
                SelectorRow(
                    title = title,
                    options = seconds,
                    value = filters.seconds,
                    label = {
                        if (it == FEATURED_NEVER) {
                            stringResource(R.string.personal_featured_seconds_never)
                        } else {
                            stringResource(R.string.personal_featured_seconds_value, it)
                        }
                    },
                    onSelect = { value -> viewModel.change { it.copy(seconds = value) } },
                    modifier = rowModifier,
                )
            }

            // Values with an order are scrolled on their line
            Refresh -> {
                SelectorRow(
                    title = title,
                    options = FeaturedRefresh.entries,
                    value = filters.refresh,
                    label = { stringResource(it.label) },
                    onSelect = { value -> viewModel.change { it.copy(refresh = value) } },
                    modifier = rowModifier.testTag("featured_refresh"),
                )
            }

            Backdrop -> {
                SelectorRow(
                    title = title,
                    description = stringResource(R.string.personal_featured_backdrop_about),
                    options = BackdropQuality.entries,
                    value = filters.backdrop,
                    label = { stringResource(it.label) },
                    onSelect = { value -> viewModel.change { it.copy(backdrop = value) } },
                    modifier = rowModifier,
                )
            }

            Rating -> {
                SelectorRow(
                    title = title,
                    options = ratings,
                    value = filters.minRating,
                    label = { ratingLabel(it) },
                    onSelect = { rating -> viewModel.change { it.copy(minRating = rating) } },
                    hint = counted(count, films = filters.type == FeaturedType.MOVIES),
                    onShown = { choosing, rating ->
                        viewModel.countFor(filters.copy(minRating = rating).takeIf { choosing })
                    },
                    modifier = rowModifier,
                )
            }

            Quality -> {
                SelectorRow(
                    title = title,
                    description = stringResource(R.string.personal_featured_quality_about),
                    options = qualityChoices(qualities, filters.quality),
                    value = filters.quality,
                    label = { stringResource(it.label) },
                    onSelect = { quality -> viewModel.change { it.copy(quality = quality) } },
                    // Only films have a quality
                    hint = counted(count, films = true),
                    onShown = { choosing, quality ->
                        viewModel.countFor(
                            filters
                                .copy(quality = quality, type = FeaturedType.MOVIES)
                                .takeIf { choosing && filters.type != FeaturedType.SERIES },
                        )
                    },
                    modifier = rowModifier,
                )
            }

            Count -> {
                SelectorRow(
                    title = title,
                    options = counts,
                    value = filters.count,
                    label = { it.toString() },
                    onSelect = { count -> viewModel.change { it.copy(count = count) } },
                    modifier = rowModifier,
                )
            }

            else -> {
                SettingRow(
                    title = title,
                    onClick = { open = preference as AppClickablePreference<FeaturedSettings> },
                    opensPanel = true,
                    modifier = rowModifier,
                    trailing = {
                        RowValue(
                            when (preference) {
                                Libraries -> {
                                    chosenNames(libraries.associate { it.itemId to it.name }, filters.libraries, true)
                                }

                                Distribution -> {
                                    stringResource(filters.distribution.label)
                                }

                                Type -> {
                                    stringResource(filters.type.label)
                                }

                                Genres -> {
                                    genresValue(GenreMarks(filters.genres, filters.excludedGenres))
                                }

                                Age -> {
                                    if (filters.ratings.isEmpty()) {
                                        stringResource(R.string.personal_featured_any)
                                    } else {
                                        // In the order of the panel
                                        (ages.filter { it in filters.ratings } + (filters.ratings - ages.toSet()))
                                            .joinToString(", ")
                                    }
                                }

                                Audio -> {
                                    languageNames(filters.audioLanguages)
                                }

                                Subtitles -> {
                                    languageNames(filters.subtitleLanguages)
                                }

                                FromYear -> {
                                    filters.fromYear?.toString() ?: stringResource(R.string.personal_featured_any)
                                }

                                Order -> {
                                    stringResource(filters.order.label)
                                }

                                else -> {
                                    ""
                                }
                            },
                        )
                    },
                )
            }
        }
    }

    val close = { open = null }

    @Composable
    fun <V> Choice(
        options: List<V>,
        current: V,
        label: @Composable (V) -> String,
        set: (FeaturedFilters, V) -> FeaturedFilters,
    ) = ChoicePanel(
        title = stringResource(open!!.title),
        options = options.map { label(it) },
        selected = options.indexOf(current),
        onSelect = { index -> viewModel.change { set(it, options[index]) } },
        onDismiss = close,
    )

    /** The first line is all of them, which is none chosen */
    @Composable
    fun Several(
        options: Map<UUID, String>,
        chosen: Set<UUID>,
        all: Int,
        set: (FeaturedFilters, Set<UUID>) -> FeaturedFilters,
    ) {
        val ids = options.keys.toList()
        MultiChoicePanel(
            title = stringResource(open!!.title),
            options = listOf(stringResource(all)) + options.values,
            checked = listOf(chosen.isEmpty()) + ids.map { it in chosen },
            onToggle = { index ->
                val id = ids.getOrNull(index - 1)
                viewModel.change {
                    set(
                        it,
                        if (id == null) {
                            emptySet()
                        } else if (id in chosen) {
                            chosen - id
                        } else {
                            chosen + id
                        },
                    )
                }
            },
            onDismiss = close,
        )
    }
    when (open) {
        Libraries -> {
            Several(
                options = libraries.associate { it.itemId to it.name },
                chosen = filters.libraries,
                all = R.string.personal_featured_all_libraries,
                set = { it, ids -> it.copy(libraries = ids) },
            )
        }

        Age -> {
            Ages(open!!.title, ages, filters.ratings, close) { chosen ->
                viewModel.change { it.copy(ratings = chosen) }
            }
        }

        Audio -> {
            Languages(open!!.title, audio, filters.audioLanguages, close) { codes ->
                viewModel.change { it.copy(audioLanguages = codes) }
            }
        }

        Subtitles -> {
            Languages(open!!.title, subtitles, filters.subtitleLanguages, close) { codes ->
                viewModel.change { it.copy(subtitleLanguages = codes) }
            }
        }

        Genres -> {
            val done = {
                viewModel.countFor(null)
                open = null
            }
            LaunchedEffect(filters.genres, filters.excludedGenres) { viewModel.countFor(filters) }
            GenresPopup(
                genres = answered,
                marks = GenreMarks(filters.genres, filters.excludedGenres),
                count = count,
                onChange = { marks -> viewModel.change { it.copy(genres = marks.only, excludedGenres = marks.never) } },
                onDismiss = done,
            )
        }

        Distribution -> {
            ChoicePanel(
                title = stringResource(Distribution.title),
                options = FeaturedDistribution.entries.map { stringResource(it.label) },
                subtitles = FeaturedDistribution.entries.map { stringResource(it.about) },
                selected = filters.distribution.ordinal,
                onSelect = { index -> viewModel.change { it.copy(distribution = FeaturedDistribution.entries[index]) } },
                onDismiss = close,
            )
        }

        Type -> {
            Choice(FeaturedType.entries, filters.type, { stringResource(it.label) }) { it, type -> it.copy(type = type) }
        }

        FromYear -> {
            val done = {
                viewModel.countFor(null)
                open = null
            }
            YearPopup(
                chosen = filters.fromYear,
                years = years,
                thisYear = LocalDate.now().year,
                count = count,
                onShown = { viewModel.countFor(filters.copy(fromYear = it)) },
                onChoose = { year ->
                    viewModel.change { it.copy(fromYear = year) }
                    done()
                },
                onDismiss = done,
            )
        }

        Order -> {
            ChoicePanel(
                title = stringResource(Order.title),
                options = FeaturedOrder.entries.map { stringResource(it.label) },
                subtitles =
                    FeaturedOrder.entries.map {
                        if (it == FeaturedOrder.DYNAMIC) stringResource(R.string.personal_featured_order_dynamic_about) else null
                    },
                selected = filters.order.ordinal,
                onSelect = { index -> viewModel.change { it.copy(order = FeaturedOrder.entries[index]) } },
                onDismiss = close,
            )
        }

        else -> {}
    }
}

/** Lowest first, "Any" at the bottom. What is chosen stays, even if there is none left */
internal fun qualityChoices(
    present: List<FeaturedQuality>?,
    chosen: FeaturedQuality,
): List<FeaturedQuality> {
    // Not known: all of them
    val there = present ?: FeaturedQuality.entries
    return (there + chosen + FeaturedQuality.ANY).distinct().sortedBy { it.ordinal }
}

/** "312 films out of 540", nothing if not known */
@Composable
private fun counted(
    count: Pair<Int, Int>?,
    films: Boolean,
): String =
    count
        ?.let {
            val words = if (films) R.string.personal_featured_count_films else R.string.personal_featured_count_titles
            stringResource(words, it.first, it.second)
        }.orEmpty()

/** The codes of a language, as the filters of the libraries hold them */
private val FilterValueOption.codes: List<String>
    get() = (value as? List<*>).orEmpty().filterIsInstance<String>()

/** "Any" or the names of the chosen ones, also of those the server no longer has */
@Composable
private fun languageNames(chosen: Set<String>): String =
    if (chosen.isEmpty()) {
        stringResource(R.string.personal_featured_any)
    } else {
        languageOptions(chosen.sorted()).joinToString(", ") { it.name }
    }

/** The first line is any language, which is none chosen; more than one means any of them */
@Composable
private fun Languages(
    title: Int,
    offered: List<FilterValueOption>,
    chosen: Set<String>,
    onDismiss: () -> Unit,
    onChoose: (Set<String>) -> Unit,
) {
    // With those chosen which the server no longer has, to take them out one at a time. The lines
    // stay while the panel is open, or the focused one could go
    val lines = remember(offered) { languageOptions((offered.flatMap { it.codes } + chosen).distinct()) }
    MultiChoicePanel(
        title = stringResource(title),
        options = listOf(stringResource(R.string.personal_featured_any)) + lines.map { it.name },
        checked = listOf(chosen.isEmpty()) + lines.map { option -> option.codes.any { it in chosen } },
        onToggle = { index ->
            val codes = lines.getOrNull(index - 1)?.codes
            onChoose(
                when {
                    codes == null -> emptySet()
                    codes.any { it in chosen } -> chosen - codes.toSet()
                    else -> chosen + codes
                },
            )
        },
        onDismiss = onDismiss,
    )
}

/** As [Languages]: the first line is any, which is none chosen */
@Composable
private fun Ages(
    title: Int,
    offered: List<String>,
    chosen: Set<String>,
    onDismiss: () -> Unit,
    onChoose: (Set<String>) -> Unit,
) {
    // With those chosen which the server no longer has, to take them out
    val lines = remember(offered) { offered + (chosen - offered.toSet()).sorted() }
    MultiChoicePanel(
        title = stringResource(title),
        options = listOf(stringResource(R.string.personal_featured_any)) + lines,
        checked = listOf(chosen.isEmpty()) + lines.map { it in chosen },
        onToggle = { index ->
            val rating = lines.getOrNull(index - 1)
            onChoose(
                when (rating) {
                    null -> emptySet()
                    in chosen -> chosen - rating
                    else -> chosen + rating
                },
            )
        },
        onDismiss = onDismiss,
    )
}

/** Their names if few, else how many */
@Composable
private fun chosenNames(
    names: Map<UUID, String>,
    chosen: Set<UUID>,
    libraries: Boolean,
): String {
    val known = names.filterKeys { it in chosen }.values
    return when {
        chosen.isEmpty() -> {
            stringResource(if (libraries) R.string.personal_featured_all_libraries else R.string.personal_featured_any)
        }

        known.size in 1..2 -> {
            known.joinToString(", ")
        }

        // Not known yet
        names.isEmpty() -> {
            ""
        }

        else -> {
            stringResource(R.string.personal_featured_chosen, known.size, names.size)
        }
    }
}

@Composable
private fun ratingLabel(rating: Int?): String =
    rating?.let { stringResource(R.string.personal_featured_rating_from, it) } ?: stringResource(R.string.personal_featured_any)

private val FeaturedDistribution.label
    get() =
        when (this) {
            FeaturedDistribution.BALANCED -> R.string.personal_featured_distribution_balanced
            FeaturedDistribution.PROPORTIONAL -> R.string.personal_featured_distribution_proportional
            FeaturedDistribution.NONE -> R.string.personal_featured_distribution_none
        }

private val FeaturedDistribution.about
    get() =
        when (this) {
            FeaturedDistribution.BALANCED -> R.string.personal_featured_distribution_balanced_about
            FeaturedDistribution.PROPORTIONAL -> R.string.personal_featured_distribution_proportional_about
            FeaturedDistribution.NONE -> R.string.personal_featured_distribution_none_about
        }

private val FeaturedType.label
    get() =
        when (this) {
            FeaturedType.ALL -> R.string.personal_featured_type_all
            FeaturedType.MOVIES -> R.string.personal_featured_type_movies
            FeaturedType.SERIES -> R.string.personal_featured_type_series
        }

private val BackdropQuality.label
    get() =
        when (this) {
            BackdropQuality.ANY -> R.string.personal_featured_any
            BackdropQuality.HD -> R.string.personal_featured_quality_hd
            BackdropQuality.FULL_HD -> R.string.personal_featured_quality_1080
            BackdropQuality.QHD -> R.string.personal_featured_quality_1440
            BackdropQuality.UHD -> R.string.personal_featured_quality_4k
        }

private val FeaturedQuality.label
    get() =
        when (this) {
            FeaturedQuality.ANY -> R.string.personal_featured_any
            FeaturedQuality.SD480 -> R.string.personal_featured_quality_480
            FeaturedQuality.SD576 -> R.string.personal_featured_quality_576
            FeaturedQuality.HD -> R.string.personal_featured_quality_hd
            FeaturedQuality.FULL_HD -> R.string.personal_featured_quality_1080
            FeaturedQuality.QHD -> R.string.personal_featured_quality_1440
            FeaturedQuality.UHD -> R.string.personal_featured_quality_4k
            FeaturedQuality.UHD8K -> R.string.personal_featured_quality_8k
        }

private val FeaturedRefresh.label
    get() =
        when (this) {
            FeaturedRefresh.OPENING -> R.string.personal_featured_refresh_opening
            FeaturedRefresh.HOUR -> R.string.personal_featured_refresh_hour
            FeaturedRefresh.HOURS_2 -> R.string.personal_featured_refresh_hours_2
            FeaturedRefresh.HOURS_4 -> R.string.personal_featured_refresh_hours_4
            FeaturedRefresh.HOURS_8 -> R.string.personal_featured_refresh_hours_8
            FeaturedRefresh.HOURS_12 -> R.string.personal_featured_refresh_hours_12
            FeaturedRefresh.DAY -> R.string.personal_featured_refresh_day
            FeaturedRefresh.DAYS_3 -> R.string.personal_featured_refresh_days_3
            FeaturedRefresh.WEEK -> R.string.personal_featured_refresh_week
            FeaturedRefresh.MANUAL -> R.string.personal_featured_refresh_manual
        }

private val FeaturedOrder.label
    get() =
        when (this) {
            FeaturedOrder.RECENT -> R.string.personal_featured_order_recent
            FeaturedOrder.RATING -> R.string.personal_featured_order_rating
            FeaturedOrder.RANDOM -> R.string.personal_featured_order_random
            FeaturedOrder.DYNAMIC -> R.string.personal_featured_order_dynamic
        }
