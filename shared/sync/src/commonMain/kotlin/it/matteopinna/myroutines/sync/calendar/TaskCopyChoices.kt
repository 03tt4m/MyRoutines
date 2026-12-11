package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.ProjectLabels
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.coroutines.flow.first

/** The Calendar settings that decide where and how a task is copied. */
internal class TaskCopyChoices(
    val target: String,
    val writable: Set<String>,
    val rules: CopyRulePreferences,
    val categoryCalendars: Map<String, String>,
    val itemCalendars: Map<String, String>,
    val events: TaskEvents,
    val addresses: PlaceAddresses,
    val projects: ProjectColors,
) {
    companion object {
        suspend fun load(
            database: MyRoutinesDatabase,
            settings: KeyValueStore,
            target: String,
            writable: Set<String>,
        ) = TaskCopyChoices(
            target,
            writable,
            CopyRulePreferences.decode(settings.observe(CopySettings.RULES).first()),
            CategoryCalendars.decode(settings.observe(CopySettings.CATEGORY_CALENDARS).first()),
            CategoryCalendars.decode(settings.observe(CopySettings.ITEM_CALENDARS).first()),
            TaskEvents.load(settings, fallback = target),
            PlaceAddresses.load(database),
            ProjectColors.load(database, ProjectLabels(settings)),
        )
    }
}
