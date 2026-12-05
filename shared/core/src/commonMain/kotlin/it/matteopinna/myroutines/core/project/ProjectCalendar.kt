package it.matteopinna.myroutines.core.project

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

private const val INTERNAL_PARTS = 3
private const val GOOGLE_PARTS = 4
private const val EVENT_PART = 3

enum class ProjectCalendarSource {
    INTERNAL,
    GOOGLE,
}

/** Stable reference; Google events use provider IDs, never the device-local cache row ID. */
data class ProjectCalendarEventReference(
    val source: ProjectCalendarSource,
    val eventId: String,
    val calendarId: String? = null,
) {
    fun encode(): String =
        when (source) {
            ProjectCalendarSource.INTERNAL -> "v1|internal|$eventId"
            ProjectCalendarSource.GOOGLE -> "v1|google|${requireNotNull(calendarId)}|$eventId"
        }

    companion object {
        private const val VERSION = "v1"

        fun internal(eventId: String) = ProjectCalendarEventReference(ProjectCalendarSource.INTERNAL, eventId)

        fun google(calendarId: String, eventId: String) =
            ProjectCalendarEventReference(ProjectCalendarSource.GOOGLE, eventId, calendarId)

        fun decode(value: String): ProjectCalendarEventReference? {
            val parts = value.split('|')
            return when {
                parts.size == INTERNAL_PARTS &&
                    parts[0] == VERSION &&
                    parts[1] == "internal" &&
                    parts[2].isNotBlank() -> {
                    internal(parts[2])
                }

                parts.size == GOOGLE_PARTS &&
                    parts[0] == VERSION &&
                    parts[1] == "google" &&
                    parts[2].isNotBlank() &&
                    parts[EVENT_PART].isNotBlank() -> {
                    google(parts[2], parts[EVENT_PART])
                }

                else -> {
                    null
                }
            }
        }
    }
}

data class ProjectCalendarEvent(
    val reference: ProjectCalendarEventReference,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val allDay: Boolean,
    val recurring: Boolean,
)

data class ProjectCalendarLink(
    val id: String,
    val reference: ProjectCalendarEventReference,
)

data class ProjectCalendarProject(
    val id: String,
    val title: String,
)

/** Visible calendar events and occurrences; internal series are expanded, Google rows remain occurrences. */
interface ProjectCalendarEventSource {
    fun observeBetween(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<ProjectCalendarEvent>>
}

/** Synced project-to-event references; the Google event details remain in the local Google cache. */
interface ProjectCalendarLinkRepository {
    fun observeProjects(): Flow<List<ProjectCalendarProject>>

    fun observeProjectEventLinks(projectId: String): Flow<List<ProjectCalendarLink>>

    fun observeProjectId(reference: ProjectCalendarEventReference): Flow<String?>

    suspend fun setProject(reference: ProjectCalendarEventReference, projectId: String?): Outcome<Unit>
}
