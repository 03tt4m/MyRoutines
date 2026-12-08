package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.routine.RoutineSchedule
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.time.MINUTES_PER_HOUR
import it.matteopinna.myroutines.database.Routine_step
import it.matteopinna.myroutines.database.toLong
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.LinkMode
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineKind
import it.matteopinna.myroutines.feature.routines.domain.RoutineLink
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
        condition = RoutineTrigger.fromStorage(null, condition),
        sourceStepId = source_step_id,
    )

internal fun RoutineRow.toDomain(stepRows: List<Routine_step>, dropped: Set<String> = emptySet()) =
    Routine(
        id = id,
        title = title,
        kind = RoutineKind.fromStorage(kind),
        notes = notes,
        schedule =
            RoutineSchedule.fromStorage(
                days,
                repeat_unit,
                repeat_interval,
                anchor_day,
                excluded_dates,
                schedule_history,
            ),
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
        targetQuantity = target_quantity?.toInt(),
        quantityUnit = quantity_unit,
        resultGoal = result_goal,
        variantNames = VariantNames.decode(variant_names),
        streakRules = StreakRules(streak_grace.toInt().coerceAtLeast(0), weekly_target?.toInt()),
        trigger = RoutineTrigger.fromStorage(trigger_mode, trigger_conditions),
        version = version,
        link =
            source_id?.let { source ->
                RoutineLink(source, source_version ?: 0, LinkMode.fromStorage(link_mode), dropped)
            },
    )
