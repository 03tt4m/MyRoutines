package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import kotlinx.coroutines.flow.Flow

/** The parts of the task repository that other repositories build on. */
class TaskSharedAccess internal constructor(
    private val streams: TaskStreams,
    private val writer: TaskWriter,
    private val checklist: TaskChecklist,
) {
    /** Used by projects: same mapping as every other task list. */
    fun observeForProject(projectId: String): Flow<List<Task>> = streams.observeForProject(projectId)

    /** Creates a task inside the caller's transaction; templates build on it. */
    internal fun insertTask(details: TaskDetails, parentId: String?): String = writer.insert(details, parentId, null)

    /** Appends a checklist item inside the caller's transaction (templates use it). */
    internal fun insertChecklistItem(
        taskId: String,
        title: String,
        parentId: String? = null,
        section: String = "",
    ): String = checklist.append(taskId, title, parentId, section)

    /** Queues the task as it is now for the sync. */
    fun recordTask(id: String) = writer.record(id)
}
