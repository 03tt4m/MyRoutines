package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.toLong
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.StreakRules
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.datetime.LocalTime
import it.matteopinna.myroutines.database.Routine as RoutineRow

internal fun Routine_step.toDomain() =
    RoutineStep(
        id = id,
        title = title,
        isPhase = is_phase != 0L,
        requirement = Requirement.fromStorage(requirement),
        minutes = minutes?.toInt(),
        variants = Variant.fromBits(variants.toInt()),
    )

internal fun RoutineRow.toDomain(stepRows: List<Routine_step>) =
    Routine(
        id = id,
        title = title,
        kind = RoutineKind.fromStorage(kind),
        notes = notes,
        schedule = RoutineSchedule.fromStorage(days, repeat_unit, repeat_interval, anchor_day, excluded_dates),
        preferredTime =
            preferred_minute?.let {
                LocalTime(
                    it.toInt() / MINUTES_PER_HOUR,
                    it.toInt() % MINUTES_PER_HOUR,
                )
            },
        defaultVariant = Variant.fromStorage(default_variant),
        steps = stepRows.map { it.toDomain() },
        completion = CompletionRule.fromStorage(completion),
        targetMinutes = target_minutes?.toInt(),
        streakRules = StreakRules(streak_grace.toInt().coerceAtLeast(0), weekly_target?.toInt()),
        trigger = RoutineTrigger.fromStorage(trigger_mode, trigger_conditions),
        version = version,
    )
