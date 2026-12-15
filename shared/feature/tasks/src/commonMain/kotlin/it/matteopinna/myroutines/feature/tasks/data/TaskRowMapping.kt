package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.TimeLeft
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskSize
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.domain.Tier
import kotlinx.datetime.LocalDate
import kotlin.time.Instant
import it.matteopinna.myroutines.database.Task as TaskRow

internal class TaskExtras(
    val progress: Map<String, Progress>,
    val tags: Map<String, List<Label>>,
    val prerequisites: Map<String, PrerequisiteSummary>,
    val trackedMinutes: Map<String, Int> = emptyMap(),
    /** The series that skip what is missed. */
    val skippingSeries: Set<String> = emptySet(),
)

internal data class PrerequisiteSummary(
    val strictOpen: Int = 0,
    val recommendedOpen: Int = 0,
    val operator: DependencyOperator = DependencyOperator.AND,
)

private const val MILLIS_PER_MINUTE = 60_000L

internal fun minutesOf(millis: Long): Int = (millis / MILLIS_PER_MINUTE).toInt()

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
        earliestDate = earliest_date?.let(LocalDate::parse),
        timeLeft =
            TimeLeft(
                writtenMinutes = remaining_minutes?.toInt(),
                writtenAtTracked = remaining_baseline_minutes?.toInt(),
            ),
        size = TaskSize.fromStorage(size),
        plannedMinute = planned_minute?.toInt(),
        dueMinute = due_minute?.toInt(),
        originEvent = origin_event,
        canAnticipate = can_anticipate != 0L,
        needsReview = needs_review != 0L,
    )
