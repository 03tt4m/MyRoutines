package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.calendar.domain.DefaultCalendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where new events go, shared across synced devices. */
class DefaultCalendarSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<DefaultCalendar> = store.observe(KEY).map(DefaultCalendar::fromStorage)

    suspend fun set(calendar: DefaultCalendar) = store.put(KEY, calendar.toStorage())

    companion object {
        const val KEY = "calendar.default_calendar"
    }
}
