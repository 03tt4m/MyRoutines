package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Instant
import it.matteopinna.myroutines.database.Task as TaskRow

/** The reading side of the tasks: every list maps rows the same way, with progress, tags and prerequisites. */
internal class TaskStreams(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    prerequisites: PrerequisiteStreams,
) {
    private val tasks = database.taskQueries
    private val checklist = database.checklistItemQueries
    private val history = database.taskStateChangeQueries

    private val childProgress: Flow<Map<String, Progress>> =
        tasks.countChildren().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate {
                (it.parent_id ?: "") to
                    Progress(
                        done = (it.done ?: 0L).toInt(),
                        total = it.total.toInt(),
                    )
            }
        }

    private val checklistProgress: Flow<Map<String, Progress>> =
        checklist.countForTasks().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate { it.task_id to Progress(done = (it.done ?: 0L).toInt(), total = it.total.toInt()) }
        }

    private val progressByTask: Flow<Map<String, Progress>> =
        combine(childProgress, checklistProgress) { children, items ->
            (children.keys + items.keys).associateWith { id ->
                (children[id] ?: Progress.NONE) +
                    (items[id] ?: Progress.NONE)
            }
        }

    private val tagsByTask: Flow<Map<String, List<Label>>> =
        database.labelQueries.selectTaskTags().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.groupBy({ it.task_id }, { Label(it.id, it.name, it.color.toInt()) })
        }

    private val trackedByTask: Flow<Map<String, Int>> =
        tasks.selectTrackedTime().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.associate { (it.task_id ?: "") to minutesOf(it.tracked_ms) }
        }

    private val skippingSeries: Flow<Set<String>> =
        database.taskRecurrenceQueries
            .selectSkippingIds()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { it.toSet() }

    /** What a task row needs besides itself: progress, tags, open prerequisites, ledger time and its series. */
    private val extras: Flow<TaskExtras> =
        combine(progressByTask, tagsByTask, prerequisites.open, trackedByTask, skippingSeries, ::TaskExtras)

    private fun TaskRow.withExtras(extras: TaskExtras): Task {
        val prerequisites = extras.prerequisites[id] ?: PrerequisiteSummary()
        val task = toDomain(extras.progress[id] ?: Progress.NONE, extras.tags[id].orEmpty())
        return task
            .copy(
                timeLeft = task.timeLeft.copy(trackedMinutes = extras.trackedMinutes[id] ?: 0),
                openStrict = prerequisites.strictOpen,
                openRecommended = prerequisites.recommendedOpen,
                dependencyOperator = prerequisites.operator,
                skipsWhenMissed = recurrence_id in extras.skippingSeries,
            )
    }

    fun observeTopLevel(): Flow<List<Task>> =
        combine(tasks.selectTopLevel().asFlow().mapToList(dispatchers.io), extras) { rows, extras ->
            rows.map { it.withExtras(extras) }
        }

    fun observeTask(id: String): Flow<Task?> =
        combine(tasks.selectById(id).asFlow().mapToOneOrNull(dispatchers.io), extras) { row, extras ->
            row?.takeIf { it.deleted_at == null }?.withExtras(extras)
        }

    fun observeSubtasks(parentId: String): Flow<List<Task>> =
        combine(tasks.selectChildren(parentId).asFlow().mapToList(dispatchers.io), extras) { rows, extras ->
            rows.map { it.withExtras(extras) }
        }

    fun observeForProject(projectId: String): Flow<List<Task>> =
        combine(tasks.selectForProject(projectId).asFlow().mapToList(dispatchers.io), extras) { rows, extras ->
            rows.map { it.withExtras(extras) }
        }

    fun observeChecklist(taskId: String): Flow<List<ChecklistItem>> =
        checklist.selectForTask(taskId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { ChecklistItem(it.id, it.task_id, it.title, it.done != 0L, it.parent_id, it.section) }
        }

    fun observeStateHistory(id: String): Flow<List<StateHistoryEntry>> =
        history.selectForTask(id).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map {
                StateHistoryEntry(
                    fromState = it.from_state?.let { state -> TaskState.fromStorage(state) },
                    toState = TaskState.fromStorage(it.to_state),
                    changedAt = Instant.fromEpochMilliseconds(it.changed_at),
                    reason = it.reason,
                )
            }
        }
}
