package com.github.damontecres.wholphin.ui.redesign.home

/*
 * When the random featured titles are drawn again: coming back to the app after some hours or on
 * another day, never while it is in use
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
import javax.inject.Inject
import javax.inject.Singleton

private const val AWAY_MS = 4 * 60 * 60 * 1000L
private const val KEY = "featured_visits"

/**
 * @param leftAt when the app was left, 0 while it is in use
 * @param number one more for each time the titles are to be drawn again
 */
@Serializable
data class FeaturedVisit(
    val leftAt: Long = 0,
    val number: Int = 0,
)

internal fun FeaturedVisit.arrived(
    now: Long,
    zone: ZoneId,
): FeaturedVisit {
    if (leftAt <= 0) return this

    fun day(at: Long) = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    val again = now - leftAt >= AWAY_MS || day(now) != day(leftAt)
    return FeaturedVisit(number = if (again) number + 1 else number)
}

@Singleton
class FeaturedVisits
    @Inject
    constructor(
        private val keyValueService: KeyValueService,
    ) {
        private val saving = Mutex()

        /** Read only after [arrived], so that a new start of the app does not draw twice */
        val number: Flow<Int> =
            flow {
                arrived()
                emitAll(keyValueService.get(KEY, FeaturedVisit()).map { it.number })
            }.distinctUntilChanged()

        suspend fun left(now: Long = System.currentTimeMillis()) = change { it.copy(leftAt = now) }

        suspend fun arrived(
            now: Long = System.currentTimeMillis(),
            zone: ZoneId = ZoneId.systemDefault(),
        ) = change { it.arrived(now, zone) }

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
