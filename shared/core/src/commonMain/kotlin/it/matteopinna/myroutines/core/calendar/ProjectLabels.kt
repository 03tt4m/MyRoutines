package it.matteopinna.myroutines.core.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** A project that takes a label of a Google calendar: its events in that calendar get that colour. */
data class ProjectLabel(
    val calendarId: String,
    val projectId: String,
    val labelId: String,
)

/**
 * Which projects go with which calendar label. A label can have several projects; a project has at most one
 * label in each calendar. [ProjectLabel.calendarId] is Google's id, the same on every device.
 */
class ProjectLabels(
    private val settings: KeyValueStore,
) {
    fun observe(): Flow<List<ProjectLabel>> = settings.observe(KEY).map { decode(it) }

    suspend fun current(): List<ProjectLabel> = observe().first()

    /** The projects of one label become exactly [projectIds]. */
    suspend fun assign(calendarId: String, labelId: String, projectIds: Set<String>) {
        val kept =
            current().filterNot {
                it.calendarId == calendarId && (it.labelId == labelId || it.projectId in projectIds)
            }
        val all = kept + projectIds.map { ProjectLabel(calendarId, it, labelId) }
        settings.put(KEY, all.joinToString("\n") { "${it.calendarId}\t${it.projectId}\t${it.labelId}" })
    }

    private fun decode(value: String?): List<ProjectLabel> =
        value
            ?.lines()
            ?.mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size == PARTS) ProjectLabel(parts[0], parts[1], parts[2]) else null
            }.orEmpty()

    companion object {
        const val KEY = "google_calendar.project_labels"
        private const val PARTS = 3
    }
}
