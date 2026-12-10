package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.HardDeadline
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayPlan
import kotlinx.datetime.LocalDate

/** A task that, as the day stands, will end after its hard deadline. */
data class LateTask(
    val id: String,
    val title: String,
    val deadline: HardDeadline,
)

/**
 * What ends after a hard deadline: proposed blocks with no room before it, tasks due by [day] that found no
 * room at all, blocks already stored too late, and days or times the user chose past the deadline.
 */
internal fun lateTasks(
    day: LocalDate,
    plan: DayPlan,
    kept: List<CalendarEvent>,
    candidates: List<Candidate>,
    scheduled: List<ScheduledTask>,
): List<LateTask> {
    val byId = candidates.associateBy { it.id }
    val proposed =
        plan.blocks.filter { it.late }.map { it.scored.candidate } +
            plan.left.map { it.candidate }.filter { it.deadline?.limitOn(day) != null }
    val stored =
        kept
            .filter { it.kind == EventKind.BLOCK && it.startDate == day }
            .mapNotNull { event ->
                val candidate = byId[event.taskId] ?: return@mapNotNull null
                val end = if (event.endDate > day) MINUTES_PER_DAY else event.endTime?.minuteOfDay() ?: 0
                candidate.takeIf { it.deadline?.isPassedBy(day, end) == true }
            }
    val plannedTooLate =
        candidates.filter { candidate ->
            val planned = candidate.plannedDate ?: return@filter false
            candidate.deadline?.let { planned > it.date } == true
        }
    val fromCandidates =
        (proposed + stored + plannedTooLate).mapNotNull { candidate ->
            candidate.deadline?.let { LateTask(candidate.id, candidate.title, it) }
        }
    val fixed =
        scheduled
            .filter { it.endsAfterDeadline && (it.day == day || it.day > requireNotNull(it.deadline).date) }
            .map { LateTask(it.id, it.title, requireNotNull(it.deadline)) }
    return (fromCandidates + fixed).distinctBy { it.id }
}
