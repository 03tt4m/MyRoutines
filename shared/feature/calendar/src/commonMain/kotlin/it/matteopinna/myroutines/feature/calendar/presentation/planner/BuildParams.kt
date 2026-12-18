package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.planner.Candidate
import it.matteopinna.myroutines.feature.calendar.domain.planner.ScoreWeights
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

/** What a Planner state is built from, apart from the weights. */
internal data class BuildParams(
    val day: LocalDate,
    val data: PlannerDayData,
    val candidates: List<Candidate>,
    val excludedIds: Set<String>,
    val now: LocalDateTime,
)

/** The plan of the selected day, worked out again whenever anything it reads changes. */
internal fun plannerStates(
    day: MutableStateFlow<LocalDate>,
    inputs: PlannerInputs,
    excluded: Flow<Set<String>>,
    weights: Flow<ScoreWeights>,
    zone: () -> TimeZone,
): Flow<PlannerUiState> =
    combine(
        combine(
            day,
            inputs.dayData(day),
            inputs.candidates,
            excluded,
            inputs.now,
        ) { selected, data, candidates, off, time ->
            BuildParams(selected, data, candidates, off, time)
        },
        weights,
    ) { params, weights ->
        buildPlannerState(
            params.day,
            params.data,
            params.candidates,
            weights,
            params.excludedIds,
            params.now,
            zone(),
        )
    }
