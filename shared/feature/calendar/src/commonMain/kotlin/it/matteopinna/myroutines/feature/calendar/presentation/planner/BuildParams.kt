package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** What a Planner state is built from, apart from the weights. */
internal data class BuildParams(
    val day: LocalDate,
    val data: PlannerDayData,
    val candidates: List<Candidate>,
    val excludedIds: Set<String>,
    val now: LocalDateTime,
)
