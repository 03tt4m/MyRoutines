package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.core.calendar.ProjectLabels
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlin.time.Clock

/** The labels the projects take, only those their calendar still has (Google refuses an unknown one). */
internal class ProjectColors(
    private val byProject: Map<Pair<String, String>, String>,
) {
    /** The label id for something of [projectIds] in the calendar with Google id [calendarId]. */
    fun labelOf(calendarId: String, projectIds: Collection<String>): String? =
        projectIds.firstNotNullOfOrNull { byProject[calendarId to it] }

    /** As a copy colour ([EventCopies.copyOf]). */
    fun copyColor(calendarId: String, projectIds: Collection<String>): String? =
        labelOf(calendarId, projectIds)?.let { EventCopies.LABEL_COLOR + it }

    companion object {
        suspend fun load(database: MyRoutinesDatabase, labels: ProjectLabels): ProjectColors {
            val calendars =
                database.googleCalendarQueries
                    .selectCalendars()
                    .executeAsList()
                    .associate { it.google_id to it.id }
            val known =
                database.googleLabelQueries
                    .selectAllLabels()
                    .executeAsList()
                    .mapTo(mutableSetOf()) { it.calendar_id to it.label_id }
            return ProjectColors(
                labels
                    .current()
                    .filter { (calendars[it.calendarId] to it.labelId) in known }
                    .associate { (it.calendarId to it.projectId) to it.labelId },
            )
        }
    }
}

/**
 * Gives their project's label to the linked Google events that have no colour: one chosen by hand is never
 * replaced. The change goes up with the next push, in the same pass.
 */
class ProjectLabelPass(
    private val database: MyRoutinesDatabase,
    private val labels: ProjectLabels,
    private val clock: Clock,
) {
    suspend fun run() {
        val colors = ProjectColors.load(database, labels)
        database.googleCopyQueries.selectUncolouredProjectEvents().executeAsList().forEach { row ->
            val label = colors.labelOf(row.calendar_google_id, listOf(row.project_id)) ?: return@forEach
            val queries = database.googleCalendarQueries
            queries.setEventColorId(null, label, row.id)
            queries.setPending(GoogleCalendarSync.PENDING_UPDATE, clock.now().toEpochMilliseconds(), row.id)
        }
    }
}
