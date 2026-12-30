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
import com.github.damontecres.wholphin.preferences.AppClickablePreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.preferences.ConditionalPreferences
import com.github.damontecres.wholphin.ui.preferences.PreferenceGroup
import com.github.damontecres.wholphin.ui.redesign.HomeFeaturedPreference
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedDistribution
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedFilters
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedOrder
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedQuality
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedTitles
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedType
import com.github.damontecres.wholphin.util.ExceptionHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** After the last change, before asking whether any title is left */
private const val CHECK_AFTER_MS = 700L

@HiltViewModel
class FeaturedSettingsViewModel
    @Inject
    constructor(
        private val titles: FeaturedTitles,
        val preferenceDataStore: DataStore<AppPreferences>,
    ) : ViewModel() {
        private val _filters = MutableStateFlow<FeaturedFilters?>(null)

        /** Null until they are read */
        val filters: StateFlow<FeaturedFilters?> = _filters

        /** Those of films & series */
        val libraries: StateFlow<List<Library>> =
            titles.libraries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

        private val saving = Mutex()

        private val _genres = MutableStateFlow<Map<UUID, String>>(emptyMap())

        /** Empty until the server answers */
        val genres: StateFlow<Map<UUID, String>> = _genres

        private val _nothingFound = MutableStateFlow(false)

        /** No title has what the filters ask */
        val nothingFound: StateFlow<Boolean> = _nothingFound

        init {
            viewModelScope.launchIO { _filters.value = titles.filters.first() }
            viewModelScope.launchIO {
                _genres.value =
                    titles
                        .genres()
                        .toList()
                        .sortedBy { it.second.lowercase() }
                        .toMap()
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

        /** What the server no longer has is forgotten with the first change */
        fun change(to: (FeaturedFilters) -> FeaturedFilters) {
            val now = _filters.value ?: return
            val new = to(now).existing(libraries.value, genres.value)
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
        genres = if (knownGenres.isEmpty()) genres else genres.filterTo(mutableSetOf()) { it in knownGenres },
        excludedGenres =
            if (knownGenres.isEmpty()) excludedGenres else excludedGenres.filterTo(mutableSetOf()) { it in knownGenres },
    )
}

/** What the page shows */
internal data class FeaturedSettings(
    val shown: Boolean,
    val filters: FeaturedFilters,
)

private fun line(title: Int) = AppClickablePreference<FeaturedSettings>(title)

private val Show = line(R.string.personal_featured_show)
private val Libraries = line(R.string.personal_featured_libraries)
private val Distribution = line(R.string.personal_featured_distribution)
private val Type = line(R.string.personal_featured_type)
private val Rating = line(R.string.personal_featured_rating)
private val Quality = line(R.string.personal_featured_quality)
private val Genres = line(R.string.genres)
private val Excluded = line(R.string.personal_featured_excluded_genres)
private val FromYear = line(R.string.personal_featured_from_year)
private val Unwatched = line(R.string.personal_featured_unwatched)
private val Order = line(R.string.personal_featured_order)
private val Reason = line(R.string.personal_featured_show_reason)
private val Count = line(R.string.personal_featured_count)
private val Reset = line(R.string.personal_featured_reset)

private val groups =
    listOf(
        PreferenceGroup(
            title = R.string.personal_home_featured,
            preferences = listOf(Show),
            conditionalPreferences =
                listOf(
                    ConditionalPreferences(
                        { it.shown },
                        listOf(Libraries, Distribution, Type, Rating, Quality, Genres, Excluded, FromYear, Unwatched, Order),
                    ),
                    ConditionalPreferences({ it.shown && it.filters.order == FeaturedOrder.DYNAMIC }, listOf(Reason)),
                    ConditionalPreferences({ it.shown }, listOf(Count, Reset)),
                ),
        ),
    )

private val ratings = listOf(null, 5, 6, 7, 8, 9)
private val counts = (3..10).toList()

/** Every five years, then every ten */
internal fun yearChoices(
    thisYear: Int,
    chosen: Int?,
): List<Int?> =
    listOf(null) +
        ((thisYear downTo thisYear - 4) + (2020 downTo 1990 step 5) + (1980 downTo 1950 step 10) + listOfNotNull(chosen))
            .filter { it <= thisYear || it == chosen }
            .distinct()
            .sortedDescending()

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
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val nothingFound by viewModel.nothingFound.collectAsStateWithLifecycle()
    val filters = (saved ?: FeaturedFilters()).existing(libraries, genres)
    val shown = HomeFeaturedPreference.getter(preferences.value)
    var open by remember { mutableStateOf<AppClickablePreference<FeaturedSettings>?>(null) }

    SettingsLayout(
        title = stringResource(R.string.personal_home_featured),
        groups = groups,
        value = { FeaturedSettings(HomeFeaturedPreference.getter(preferences.value), saved ?: FeaturedFilters()) },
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

            // Values with an order are scrolled on their line
            Rating -> {
                SelectorRow(
                    title = title,
                    options = ratings,
                    value = filters.minRating,
                    label = { ratingLabel(it) },
                    onSelect = { rating -> viewModel.change { it.copy(minRating = rating) } },
                    modifier = rowModifier,
                )
            }

            Quality -> {
                SelectorRow(
                    title = title,
                    description = stringResource(R.string.personal_featured_quality_about),
                    options = FeaturedQuality.entries,
                    value = filters.quality,
                    label = { stringResource(it.label) },
                    onSelect = { quality -> viewModel.change { it.copy(quality = quality) } },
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
                                    chosenNames(genres, filters.genres, false)
                                }

                                Excluded -> {
                                    if (filters.excludedGenres.isEmpty()) {
                                        stringResource(R.string.personal_featured_no_genre)
                                    } else {
                                        chosenNames(genres, filters.excludedGenres, false)
                                    }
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

        Genres -> {
            Several(
                options = genres,
                chosen = filters.genres,
                all = R.string.personal_featured_any,
                set = { it, ids -> it.copy(genres = ids) },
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

        Excluded -> {
            Several(
                options = genres,
                chosen = filters.excludedGenres,
                all = R.string.personal_featured_no_genre,
                set = { it, ids -> it.copy(excludedGenres = ids) },
            )
        }

        Type -> {
            Choice(FeaturedType.entries, filters.type, { stringResource(it.label) }) { it, type -> it.copy(type = type) }
        }

        FromYear -> {
            Choice(
                remember(filters.fromYear) { yearChoices(LocalDate.now().year, filters.fromYear) },
                filters.fromYear,
                { it?.toString() ?: stringResource(R.string.personal_featured_any) },
            ) { it, year -> it.copy(fromYear = year) }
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

private val FeaturedQuality.label
    get() =
        when (this) {
            FeaturedQuality.ANY -> R.string.personal_featured_any
            FeaturedQuality.HD -> R.string.personal_featured_quality_hd
            FeaturedQuality.UHD -> R.string.personal_featured_quality_4k
        }

private val FeaturedOrder.label
    get() =
        when (this) {
            FeaturedOrder.RECENT -> R.string.personal_featured_order_recent
            FeaturedOrder.RATING -> R.string.personal_featured_order_rating
            FeaturedOrder.RANDOM -> R.string.personal_featured_order_random
            FeaturedOrder.DYNAMIC -> R.string.personal_featured_order_dynamic
        }
