package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.TimeLeft
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.database.SelectPlannable
import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import kotlinx.datetime.LocalDate

private const val MILLIS_PER_MINUTE = 60_000L

/** A plannable task of the shared schema as the Planner sees it; [titles] names its place. */
internal fun SelectPlannable.toCandidate(titles: Map<String, String>): Candidate =
    Candidate(
        id = id,
        title = title,
        priority = priority.toInt(),
        asap = asap != 0L,
        dueDate = due_date?.let(LocalDate::parse),
        hardDeadline = hard_deadline != 0L,
        dueMinute = due_minute?.toInt(),
        plannedDate = planned_date?.let(LocalDate::parse),
        estimateMinutes = estimate_minutes?.toInt(),
        tier = PlanTier.fromStorage(tier),
        inProgress = state == "IN_PROGRESS",
        context = WorkContext.fromStorage(context),
        energy = Energy.fromStorage(energy),
        startDate = start_date?.let(LocalDate::parse),
        preferredDate = preferred_date?.let(LocalDate::parse),
        estimateMinMinutes = estimate_min_minutes?.toInt(),
        estimateMaxMinutes = estimate_max_minutes?.toInt(),
        opportunistic = opportunistic != 0L,
        earliestDate = earliest_date?.let(LocalDate::parse),
        placeId = place_id,
        placeTitle = place_id?.let(titles::get),
        canAnticipate = can_anticipate != 0L,
        unblocks = unblocks.toInt(),
        timeLeft =
            TimeLeft(
                trackedMinutes = (tracked_ms / MILLIS_PER_MINUTE).toInt(),
                writtenMinutes = remaining_minutes?.toInt(),
                writtenAtTracked = remaining_baseline_minutes?.toInt(),
            ),
    )
