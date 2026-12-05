package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.feature.calendar.domain.planner.RoutineVariantReason
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.variant_full
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_free
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_high_energy
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_low_energy
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_low_free_time
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_low_time
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_overload
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_recovery
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_study
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_travel
import it.matteopinna.myroutines.feature.calendar.resources.variant_reason_workout
import it.matteopinna.myroutines.feature.calendar.resources.variant_short
import it.matteopinna.myroutines.feature.calendar.resources.variant_standard
import org.jetbrains.compose.resources.StringResource

internal fun RoutineVariant.label(): StringResource =
    when (this) {
        RoutineVariant.SHORT -> Res.string.variant_short
        RoutineVariant.STANDARD -> Res.string.variant_standard
        RoutineVariant.FULL -> Res.string.variant_full
    }

internal fun RoutineVariantReason.label(): StringResource =
    when (this) {
        RoutineVariantReason.OVERLOAD -> Res.string.variant_reason_overload
        RoutineVariantReason.LOW_ENERGY -> Res.string.variant_reason_low_energy
        RoutineVariantReason.HIGH_ENERGY -> Res.string.variant_reason_high_energy
        RoutineVariantReason.PROFILE_RECOVERY -> Res.string.variant_reason_recovery
        RoutineVariantReason.PROFILE_LOW_TIME -> Res.string.variant_reason_low_time
        RoutineVariantReason.PROFILE_FREE -> Res.string.variant_reason_free
        RoutineVariantReason.PROFILE_TRAVEL -> Res.string.variant_reason_travel
        RoutineVariantReason.PROFILE_STUDY -> Res.string.variant_reason_study
        RoutineVariantReason.PROFILE_WORKOUT -> Res.string.variant_reason_workout
        RoutineVariantReason.LOW_FREE_TIME -> Res.string.variant_reason_low_free_time
    }
