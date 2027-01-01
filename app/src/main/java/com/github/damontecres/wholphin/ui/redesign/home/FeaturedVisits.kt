package com.github.damontecres.wholphin.ui.redesign.home

/*
 * When the random featured titles are drawn again: as often as the user chose, on the occasions when
 * the app is opened or the Home is come back to, never while it is on screen
 */

import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.damontecres.wholphin.services.KeyValueService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val HOUR_MS = 60 * 60 * 1000L
private const val KEY = "featured_visits"

/**
 * How often the random titles change, counted from the last change
 *
 * @param hours that have to pass, or [days] which have to begin
 */
@Serializable
enum class FeaturedRefresh(
    private val hours: Int = 0,
    private val days: Int = 0,
) {
    OPENING,
    HOUR(hours = 1),
    HOURS_2(hours = 2),
    HOURS_4(hours = 4),
    HOURS_8(hours = 8),
    HOURS_12(hours = 12),
    DAY(days = 1),
    DAYS_3(days = 3),
    WEEK(days = 7),
    MANUAL,
    ;

    /**
     * @param changedAt when the titles last changed
     * @param drawnVisit the opening of the app of the last time they were looked at, [visit] that of now
     */
    internal fun due(
        changedAt: Long,
        drawnVisit: Int,
        visit: Int,
        now: Long,
        zone: ZoneId,
    ): Boolean {
        fun day(at: Long) = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
        return when {
            this == OPENING -> visit != drawnVisit
            hours > 0 -> now - changedAt >= hours * HOUR_MS
            days > 0 -> ChronoUnit.DAYS.between(day(changedAt), day(now)) >= days
            else -> false
        }
    }
}

/**
 * @param leftAt when the app was left, 0 while it is in use
 * @param number one more for each time the app is opened or resumed
 */
@Serializable
data class FeaturedVisit(
    val leftAt: Long = 0,
    val number: Int = 0,
)

/** @param started the app starts now, also if it could not say when it was left */
internal fun FeaturedVisit.arrived(started: Boolean = false): FeaturedVisit =
    if (leftAt <= 0 && !started) this else FeaturedVisit(number = number + 1)

@Singleton
class FeaturedVisits
    @Inject
    constructor(
        private val keyValueService: KeyValueService,
    ) {
        private val saving = Mutex()
        private var started = false

        /** Read only after [arrived], so that a new start of the app does not draw twice */
        val number: Flow<Int> =
            flow {
                arrived()
                emitAll(keyValueService.get(KEY, FeaturedVisit()).map { it.number })
            }.distinctUntilChanged()

        suspend fun left(now: Long = System.currentTimeMillis()) = change { it.copy(leftAt = now) }

        suspend fun arrived() = change { visit -> visit.arrived(!started).also { started = true } }

        private suspend fun change(to: (FeaturedVisit) -> FeaturedVisit) =
            saving.withLock {
                var now = FeaturedVisit()
                keyValueService.dataStore.updateData { preferences ->
                    val key = stringPreferencesKey(KEY)
                    now = preferences[key]?.let { keyValueService.json.decodeFromString<FeaturedVisit>(it) } ?: FeaturedVisit()
                    preferences.toMutablePreferences().apply { set(key, keyValueService.json.encodeToString(to(now))) }
                }
                Unit
            }
    }
