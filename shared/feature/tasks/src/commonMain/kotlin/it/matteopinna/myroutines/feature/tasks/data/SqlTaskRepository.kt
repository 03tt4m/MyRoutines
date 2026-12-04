package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.Checklist_item
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.ChecklistItem
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.DependencyEvaluator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyTreeRuleCodec
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.StateHistoryEntry
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.domain.TaskRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant
import it.matteopinna.myroutines.database.Task as TaskRow

class SqlTaskRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
    private val recurrences: TaskRecurrences,
    private val reminders: ReminderCopier,
    private val fieldValues: TaskFieldValuesProvider? = null,
    private val signals: RuleContextProvider = EmptyRuleContextProvider,
) : TaskRepository {
    private val tasks = database.taskQueries
    private val checklist = database.checklistItemQueries
    private val history = database.taskStateChangeQueries

    /** Reads a custom field value of a task, or null when no provider is wired. */
    private val fields: (String, String) -> String? =
        fieldValues?.let { provider -> { id, fieldId -> provider.get(id, fieldId) } } ?: { _, _ -> null }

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

    /** Open prerequisites per task from the flat edges, applying OR only to the strict set. */
    private val flatPrerequisites: Flow<Map<String, PrerequisiteSummary>> =
        database.taskDependencyQueries.countOpenPrerequisites().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.groupBy { it.task_id }.mapValues { (_, groups) ->
                val strict = groups.filter { it.kind == DependencyKind.STRICT.name }
                val strictOpen =
                    when {
                        strict.isEmpty() -> {
                            0
                        }

                        strict.any { it.dependency_operator == DependencyOperator.AND.name } -> {
                            strict.sumOf { it.open_count }.toInt()
                        }

                        strict.sumOf { it.closed_count } > 0 -> {
                            0
                        }

                        else -> {
                            strict.sumOf { it.open_count }.toInt()
                        }
                    }
                val recommended =
                    groups
                        .filter { it.kind == DependencyKind.RECOMMENDED.name }
                        .sumOf { it.open_count }
                        .toInt()
                PrerequisiteSummary(
                    strictOpen = strictOpen,
                    recommendedOpen = recommended,
                    operator =
                        DependencyOperator.fromStorage(strict.firstOrNull()?.dependency_operator.orEmpty()),
                )
            }
        }

    /** Tasks with a nested tree: their blocked/confirm state, evaluated against the other tasks' states. */
    private val treeSummaries: Flow<Map<String, PrerequisiteSummary>> =
        combine(
            database.taskQueries
                .selectTreeTasks()
                .asFlow()
                .mapToList(dispatchers.io),
            database.taskQueries
                .selectAllStates()
                .asFlow()
                .mapToList(dispatchers.io),
        ) { treeRows, stateRows ->
            val states = stateRows.associate { it.id to TaskState.fromStorage(it.state) }
            val state = { id: String -> states[id] ?: TaskState.TODO }
            treeRows.associate { row ->
                val node = DependencyTreeRuleCodec.decode(row.dependency_tree)
                val blocked = node != null && DependencyEvaluator.isBlocked(node, state, fields, signals)
                val confirm = node != null && DependencyEvaluator.needsConfirmation(node, state, fields, signals)
                row.id to
                    PrerequisiteSummary(
                        strictOpen = if (blocked) 1 else 0,
                        recommendedOpen = if (confirm && !blocked) 1 else 0,
                        operator = (node as? DependencyNode.Group)?.operator ?: DependencyOperator.AND,
                    )
            }
        }

    /** Open prerequisites per task: the nested tree wins over the flat edges for the tasks that have one. */
    private val openPrerequisites: Flow<Map<String, PrerequisiteSummary>> =
        combine(flatPrerequisites, treeSummaries) { flat, tree -> flat + tree }

    /** What a task row needs besides itself: progress, tags and open prerequisites. */
    private val extras: Flow<TaskExtras> = combine(progressByTask, tagsByTask, openPrerequisites, ::TaskExtras)

    private fun TaskRow.withExtras(extras: TaskExtras): Task {
        val prerequisites = extras.prerequisites[id] ?: PrerequisiteSummary()
        return toDomain(extras.progress[id] ?: Progress.NONE, extras.tags[id].orEmpty())
            .copy(
                openStrict = prerequisites.strictOpen,
                openRecommended = prerequisites.recommendedOpen,
                dependencyOperator = prerequisites.operator,
            )
    }

    override fun observeTopLevel(): Flow<List<Task>> =
        combine(tasks.selectTopLevel().asFlow().mapToList(dispatchers.io), extras) { rows, extras ->
            rows.map { it.withExtras(extras) }
        }

    override fun observeTask(id: String): Flow<Task?> =
        combine(tasks.selectById(id).asFlow().mapToOneOrNull(dispatchers.io), extras) { row, extras ->
            row?.takeIf { it.deleted_at == null }?.withExtras(extras)
        }

    override fun observeSubtasks(parentId: String): Flow<List<Task>> =
        combine(tasks.selectChildren(parentId).asFlow().mapToList(dispatchers.io), extras) { rows, extras ->
            rows.map { it.withExtras(extras) }
        }

    /** Used by projects: same mapping as every other task list. */
    fun observeForProject(projectId: String): Flow<List<Task>> =
        combine(tasks.selectForProject(projectId).asFlow().mapToList(dispatchers.io), extras) { rows, extras ->
            rows.map { it.withExtras(extras) }
        }

    override fun observeChecklist(taskId: String): Flow<List<ChecklistItem>> =
        checklist.selectForTask(taskId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { ChecklistItem(it.id, it.task_id, it.title, it.done != 0L) }
        }

    override fun observeStateHistory(id: String): Flow<List<StateHistoryEntry>> =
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

    override suspend fun create(details: TaskDetails, parentId: String?): Outcome<String> {
        validate(details)?.let { return it }
        return writing { insertTask(details, parentId, sourceInboxId = null) }
    }

    override suspend fun createFromInbox(inboxItemId: String, details: TaskDetails): Outcome<String> {
        validate(details)?.let { return it }
        return writing {
            val id = insertTask(details, parentId = null, sourceInboxId = inboxItemId)
            val inbox = database.inboxItemQueries
            inbox.markProcessed(
                processedAt = now(),
                convertedType = SyncPayloads.TASK,
                convertedId = id,
                id = inboxItemId,
            )
            val row = inbox.selectById(inboxItemId).executeAsOne()
            outbox.record(
                SyncPayloads.INBOX_ITEM,
                row.id,
                row.version,
                SyncOperation.UPSERT,
                SyncPayloads.inboxItem(row),
                SyncPayloads.VERSION,
            )
            id
        }
    }

    override suspend fun updateDetails(id: String, details: TaskDetails): Outcome<Unit> {
        val stored = tasks.selectById(id).executeAsOneOrNull()
        validate(details, stored)?.let { return it }
        return writing {
            val current = tasks.selectById(id).executeAsOneOrNull() ?: return@writing
            tasks.updateDetails(
                title = details.title.trim(),
                notes = details.notes,
                priority = details.priority.level.toLong(),
                asap = details.asap.toLong(),
                dueDate = details.dueDate?.toString(),
                hardDeadline = details.hardDeadline.toLong(),
                plannedDate = details.plannedDate?.toString(),
                estimateMinutes = details.estimateMinutes?.toLong(),
                projectId = details.projectId,
                categoryId = details.categoryId,
                tier = details.tier.name,
                originalDueDate = originalDueAfter(current, details.dueDate),
                context = details.context?.name,
                energy = details.energy?.name,
                milestoneId = milestoneOf(details),
                placeId = livePlace(details.placeId),
                nextPlaceId = livePlace(details.nextPlaceId),
                startDate = details.startDate?.toString(),
                preferredDate = details.preferredDate?.toString(),
                estimateMin = details.estimateMinMinutes?.toLong(),
                estimateMax = details.estimateMaxMinutes?.toLong(),
                opportunistic = details.opportunistic.toLong(),
                difficulty = details.difficulty?.toLong(),
                updatedAt = now(),
                id = id,
            )
            recordTask(id)
        }
    }

    override suspend fun setParent(id: String, parentId: String?): Outcome<Unit> {
        // A task cannot be its own parent, and there is only one level of subtasks.
        if (parentId == id) return cycleFailure()
        val current = tasks.selectById(id).executeAsOneOrNull() ?: return Outcome.Success(Unit)
        if (current.deleted_at != null) return Outcome.Success(Unit)
        // The new parent must exist, be open and not already a subtask (one level only).
        if (parentId != null) {
            val parent = tasks.selectById(parentId).executeAsOneOrNull()
            if (parent == null || parent.deleted_at != null) return Outcome.Success(Unit)
            if (parent.parent_id != null) return cycleFailure()
            // A parent cannot be a descendant of the task: walk up from the parent to the root.
            var cursor: String? = parentId
            while (cursor != null) {
                if (cursor == id) return cycleFailure()
                cursor = tasks.selectById(cursor).executeAsOneOrNull()?.parent_id
            }
        }
        return writing {
            tasks.setParent(parentId = parentId, updatedAt = now(), id = id)
            recordTask(id)
        }
    }

    private fun cycleFailure(): Outcome.Failure =
        Outcome.Failure(
            AppError.Validation(
                "parentId",
                "Cannot move a task under itself or a descendant",
                AppError.Validation.Reason.CYCLE,
            ),
        )

    override suspend fun setState(id: String, state: TaskState, reason: String?): Outcome<Unit> {
        val outcome =
            writing {
                val current = tasks.selectById(id).executeAsOneOrNull() ?: return@writing emptyList()
                if (current.state == state.name) return@writing emptyList()
                val now = now()
                tasks.updateState(
                    state = state.name,
                    completedAt = if (state == TaskState.COMPLETED) now else null,
                    updatedAt = now,
                    id = id,
                )
                history.insert(id, current.state, state.name, now, outbox.deviceId(), reason)
                recordTask(id)
                val wasOpen = TaskState.fromStorage(current.state).isOpen
                when {
                    wasOpen && !state.isOpen -> {
                        val today = clock.today(zones.current())
                        recurrences.onClosed(current, today, today)
                    }

                    !wasOpen && state.isOpen -> {
                        emptyList<CreatedOccurrence>().also { recurrences.onReopened(current) }
                    }

                    else -> {
                        emptyList()
                    }
                }
            }
        return outcome.map { created -> created.forEach { reminders.copy(it.templateId, it.id) } }
    }

    override suspend fun completeWithChildren(id: String): Outcome<Unit> {
        val outcome =
            writing {
                val current = tasks.selectById(id).executeAsOneOrNull() ?: return@writing emptyList()
                val children =
                    tasks
                        .selectChildren(id)
                        .executeAsList()
                        .filter { it.deleted_at == null && TaskState.fromStorage(it.state).isOpen }
                val now = now()
                // Complete the parent and every open subtask, recording each state change.
                val toComplete = listOf(current) + children
                toComplete.forEach { row ->
                    if (row.state != TaskState.COMPLETED.name) {
                        tasks.updateState(
                            state = TaskState.COMPLETED.name,
                            completedAt = now,
                            updatedAt = now,
                            id = row.id,
                        )
                        history.insert(row.id, row.state, TaskState.COMPLETED.name, now, outbox.deviceId(), null)
                        recordTask(row.id)
                    }
                }
                val wasOpen = TaskState.fromStorage(current.state).isOpen
                when {
                    wasOpen -> {
                        val today = clock.today(zones.current())
                        recurrences.onClosed(current, today, today)
                    }

                    else -> {
                        emptyList()
                    }
                }
            }
        return outcome.map { created -> created.forEach { reminders.copy(it.templateId, it.id) } }
    }

    override suspend fun delete(id: String): Outcome<Unit> = setDeleted(id, now())

    override suspend fun restore(id: String): Outcome<Unit> = setDeleted(id, null)

    /** Deleting an occurrence also stops its series: otherwise the task would come back the next day. */
    private suspend fun setDeleted(id: String, deletedAt: Long?): Outcome<Unit> =
        writing {
            val affected = listOf(id) + tasks.selectChildrenIncludingDeleted(id).executeAsList()
            tasks.setDeleted(deletedAt = deletedAt, updatedAt = now(), id = id)
            affected.forEach(::recordTask)
            tasks.selectById(id).executeAsOneOrNull()?.recurrence_id?.let {
                if (deletedAt != null) recurrences.stop(it) else recurrences.resume(it)
            }
        }

    override suspend fun addChecklistItem(taskId: String, title: String): Outcome<Unit> {
        val text = title.trim()
        if (text.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("title", "Empty checklist item", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return writing {
            val id = ids.newId()
            val position = checklist.maxPosition(taskId).executeAsOne() + 1
            checklist.insert(id, taskId, text, position, now(), now())
            recordChecklistItem(id)
        }
    }

    override suspend fun setChecklistItemDone(itemId: String, done: Boolean): Outcome<Unit> =
        writing {
            checklist.setDone(done = done.toLong(), updatedAt = now(), id = itemId)
            recordChecklistItem(itemId)
        }

    override suspend fun renameChecklistItem(itemId: String, title: String): Outcome<Unit> {
        val text = title.trim()
        if (text.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("title", "Empty checklist item", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return writing {
            checklist.rename(title = text, updatedAt = now(), id = itemId)
            recordChecklistItem(itemId)
        }
    }

    override suspend fun deleteChecklistItem(itemId: String): Outcome<Unit> =
        writing {
            checklist.setDeleted(deletedAt = now(), updatedAt = now(), id = itemId)
            recordChecklistItem(itemId)
        }

    override suspend fun reorderChecklist(taskId: String, orderedIds: List<String>): Outcome<Unit> =
        writing {
            orderedIds.forEachIndexed { index, itemId ->
                checklist.setPosition(position = index.toLong() + 1, updatedAt = now(), id = itemId)
                recordChecklistItem(itemId)
            }
        }

    /** Appends a checklist item inside the caller's transaction (templates use it). */
    internal fun insertChecklistItem(taskId: String, title: String) {
        val id = ids.newId()
        checklist.insert(id, taskId, title.trim(), checklist.maxPosition(taskId).executeAsOne() + 1, now(), now())
        recordChecklistItem(id)
    }

    /** Creates a task inside the caller's transaction; templates build on it. */
    internal fun insertTask(details: TaskDetails, parentId: String?, sourceInboxId: String? = null): String {
        val id = ids.newId()
        val now = now()
        tasks.insert(
            id = id,
            parent_id = parentId,
            title = details.title.trim(),
            notes = details.notes,
            state = TaskState.TODO.name,
            priority = details.priority.level.toLong(),
            asap = details.asap.toLong(),
            due_date = details.dueDate?.toString(),
            hard_deadline = details.hardDeadline.toLong(),
            planned_date = details.plannedDate?.toString(),
            estimate_minutes = details.estimateMinutes?.toLong(),
            position = tasks.maxPosition(parentId).executeAsOne() + 1,
            source_inbox_id = sourceInboxId,
            created_at = now,
            updated_at = now,
            project_id = details.projectId,
            category_id = details.categoryId,
            tier = details.tier.name,
            place_id = livePlace(details.placeId),
            next_place_id = livePlace(details.nextPlaceId),
        )
        if (details.context != null || details.energy != null) {
            tasks.setContextEnergy(context = details.context?.name, energy = details.energy?.name, id = id)
        }
        milestoneOf(details)?.let { tasks.setMilestone(milestoneId = it, id = id) }
        tasks.setSchedule(
            startDate = details.startDate?.toString(),
            preferredDate = details.preferredDate?.toString(),
            estimateMin = details.estimateMinMinutes?.toLong(),
            estimateMax = details.estimateMaxMinutes?.toLong(),
            opportunistic = details.opportunistic.toLong(),
            difficulty = details.difficulty?.toLong(),
            id = id,
        )
        history.insert(id, null, TaskState.TODO.name, now, outbox.deviceId(), null)
        recordTask(id)
        return id
    }

    /** [id] if that place still exists: an editor draft may hold one deleted meanwhile. */
    private fun livePlace(id: String?): String? =
        id?.takeIf {
            database.placeQueries
                .selectById(it)
                .executeAsOneOrNull()
                ?.let { row -> row.deleted_at == null } ==
                true
        }

    /** The milestone of [details] if it belongs to its project and still exists; otherwise none. */
    private fun milestoneOf(details: TaskDetails): String? {
        val id = details.milestoneId ?: return null
        val milestone = database.projectMilestoneQueries.selectById(id).executeAsOneOrNull() ?: return null
        return id.takeIf { milestone.deleted_at == null && milestone.project_id == details.projectId }
    }

    fun recordTask(id: String) {
        val row = tasks.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(SyncPayloads.TASK, id, row.version, operation, SyncPayloads.task(row), SyncPayloads.VERSION)
    }

    private fun recordChecklistItem(id: String) {
        val row: Checklist_item = checklist.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.CHECKLIST_ITEM,
            id,
            row.version,
            operation,
            SyncPayloads.checklistItem(row),
            SyncPayloads.VERSION,
        )
    }

    /** Moving a deadline that has already passed keeps the first one (spec §3 Overdue). */
    private fun originalDueAfter(current: TaskRow, newDue: LocalDate?): String? {
        val oldDue = current.due_date ?: return current.original_due_date
        val moved = newDue?.toString() != oldDue && LocalDate.parse(oldDue) < clock.today(zones.current())
        return current.original_due_date ?: oldDue.takeIf { moved }
    }

    /**
     * [stored] is the row being edited: a schedule rule it already breaks (an older version of the app can
     * move a deadline before the start) does not block the edit of other fields.
     */
    private fun validate(details: TaskDetails, stored: TaskRow? = null): Outcome.Failure? {
        val startMoved =
            stored == null ||
                stored.start_date != details.startDate?.toString() ||
                stored.due_date != details.dueDate?.toString()
        val rangeChanged =
            stored == null ||
                stored.estimate_min_minutes?.toInt() != details.estimateMinMinutes ||
                stored.estimate_max_minutes?.toInt() != details.estimateMaxMinutes
        val difficultyChanged = stored == null || stored.difficulty?.toInt() != details.difficulty
        return when {
            details.title.isBlank() -> {
                invalid("title", "Title is required", AppError.Validation.Reason.MISSING_TEXT)
            }

            (details.estimateMinutes ?: 0) < 0 -> {
                invalid("estimateMinutes", "Negative estimate", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            startMoved && details.startsAfterDue -> {
                invalid("startDate", "Start after the deadline", AppError.Validation.Reason.END_BEFORE_START)
            }

            rangeChanged && listOfNotNull(details.estimateMinMinutes, details.estimateMaxMinutes).any { it <= 0 } -> {
                invalid("estimateRange", "Estimate must be positive", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            rangeChanged && details.hasInvertedEstimate -> {
                invalid("estimateRange", "Minimum above maximum", AppError.Validation.Reason.END_BEFORE_START)
            }

            difficultyChanged && details.difficulty != null && details.difficulty !in DIFFICULTY_RANGE -> {
                invalid("difficulty", "Difficulty out of range", AppError.Validation.Reason.OUT_OF_RANGE)
            }

            else -> {
                null
            }
        }
    }

    private fun invalid(field: String, message: String, reason: AppError.Validation.Reason): Outcome.Failure =
        Outcome.Failure(AppError.Validation(field, message, reason))

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)
}

private fun Boolean.toLong(): Long = if (this) 1L else 0L

private class TaskExtras(
    val progress: Map<String, Progress>,
    val tags: Map<String, List<Label>>,
    val prerequisites: Map<String, PrerequisiteSummary>,
)

private data class PrerequisiteSummary(
    val strictOpen: Int = 0,
    val recommendedOpen: Int = 0,
    val operator: DependencyOperator = DependencyOperator.AND,
)

internal fun TaskRow.toDomain(progress: Progress, tags: List<Label> = emptyList()): Task =
    Task(
        id = id,
        parentId = parent_id,
        title = title,
        notes = notes,
        state = TaskState.fromStorage(state),
        priority = Priority.fromLevel(priority),
        asap = asap != 0L,
        dueDate = due_date?.let(LocalDate::parse),
        hardDeadline = hard_deadline != 0L,
        plannedDate = planned_date?.let(LocalDate::parse),
        estimateMinutes = estimate_minutes?.toInt(),
        createdAt = Instant.fromEpochMilliseconds(created_at),
        completedAt = completed_at?.let(Instant::fromEpochMilliseconds),
        progress = progress,
        projectId = project_id,
        categoryId = category_id,
        tags = tags,
        tier = Tier.fromStorage(tier),
        recurrenceId = recurrence_id,
        originalDueDate = original_due_date?.let(LocalDate::parse),
        context = WorkContext.fromStorage(context),
        energy = Energy.fromStorage(energy),
        milestoneId = milestone_id,
        placeId = place_id,
        nextPlaceId = next_place_id,
        startDate = start_date?.let(LocalDate::parse),
        preferredDate = preferred_date?.let(LocalDate::parse),
        estimateMinMinutes = estimate_min_minutes?.toInt(),
        estimateMaxMinutes = estimate_max_minutes?.toInt(),
        opportunistic = opportunistic != 0L,
        difficulty = difficulty?.toInt(),
    )
