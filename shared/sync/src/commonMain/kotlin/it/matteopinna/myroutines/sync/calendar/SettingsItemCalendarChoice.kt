package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.calendar.CalendarOption
import it.matteopinna.myroutines.core.calendar.ItemCalendarChoice
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Kept as a synced setting, like the category calendars: no new column on events and tasks. */
internal class SettingsItemCalendarChoice(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val dispatchers: AppDispatchers,
) : ItemCalendarChoice {
    override fun observeCalendars(): Flow<List<CalendarOption>> =
        database.googleCalendarQueries
            .selectCalendars()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows
                    .filter { it.access_role in GooglePush.PUSH_ROLES }
                    .map { CalendarOption(it.google_id, it.title) }
            }

    override fun observeChoice(itemId: String): Flow<String?> =
        settings.observe(CopySettings.ITEM_CALENDARS).map { CategoryCalendars.decode(it)[itemId] }

    override suspend fun choose(itemId: String, calendarId: String?) {
        val map = CategoryCalendars.decode(settings.observe(CopySettings.ITEM_CALENDARS).first())
        val updated = if (calendarId == null) map - itemId else map + (itemId to calendarId)
        settings.put(CopySettings.ITEM_CALENDARS, CategoryCalendars.encode(updated))
    }
}
