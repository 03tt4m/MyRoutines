package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.work.Energy

/** Explainable reasons why the Planner suggests a different routine variant (spec §4, §7). */
enum class RoutineVariantReason {
    OVERLOAD,
    LOW_ENERGY,
    HIGH_ENERGY,
    PROFILE_RECOVERY,
    PROFILE_LOW_TIME,
    PROFILE_FREE,
    PROFILE_TRAVEL,
    PROFILE_STUDY,
    PROFILE_WORKOUT,
    LOW_FREE_TIME,
}

data class RoutineVariantAdvice(
    val routine: RoutinePlanCandidate,
    val suggested: RoutineVariant,
    val reasons: List<RoutineVariantReason>,
    val defaultMinutes: Int?,
    val suggestedMinutes: Int?,
) {
    val differsFromDefault: Boolean get() = suggested != routine.defaultVariant

    /** Positive when the suggested variant takes fewer minutes than the default. */
    val savedMinutes: Int?
        get() =
            if (defaultMinutes != null && suggestedMinutes != null) {
                defaultMinutes - suggestedMinutes
            } else {
                null
            }
}

/**
 * Advises which variant of a planned routine fits the day (spec §4 Variants, §7 Daily profiles / Overload).
 *
 * Constraints (overload, low energy, tight profiles, missing free time) prevail over expansion: a full
 * variant is never suggested on an overloaded or low-energy day. Every suggestion lists its reasons.
 */
object RoutineVariantAdvisor {
    fun advise(
        routine: RoutinePlanCandidate,
        profile: DayProfile,
        situation: DaySituation,
        overloadMinutes: Int,
        freeMinutes: Int,
    ): RoutineVariantAdvice {
        val defaultVariant = routine.defaultVariant
        val defaultMinutes = routine.minutesFor(defaultVariant)
        if (routine.doneOnDay || routine.activeRunId != null) {
            return RoutineVariantAdvice(routine, defaultVariant, emptyList(), defaultMinutes, defaultMinutes)
        }

        val available = routine.availableVariants
        val downscaleReasons =
            collectDownscaleReasons(routine, profile, situation, overloadMinutes, freeMinutes, defaultMinutes)
        if (downscaleReasons.isNotEmpty()) {
            val timeOnly =
                downscaleReasons.all {
                    it == RoutineVariantReason.OVERLOAD || it == RoutineVariantReason.LOW_FREE_TIME
                }
            val candidate = pickShorterVariant(routine, available, defaultVariant, defaultMinutes, timeOnly)
            if (candidate != null && candidate != defaultVariant) {
                return RoutineVariantAdvice(
                    routine = routine,
                    suggested = candidate,
                    reasons = downscaleReasons,
                    defaultMinutes = defaultMinutes,
                    suggestedMinutes = routine.minutesFor(candidate),
                )
            }
            return RoutineVariantAdvice(routine, defaultVariant, emptyList(), defaultMinutes, defaultMinutes)
        }

        val upscaleReasons = collectUpscaleReasons(routine, profile, situation)
        if (upscaleReasons.isNotEmpty()) {
            val target = pickLongerVariant(routine, available, defaultVariant, defaultMinutes, freeMinutes)
            if (target != null && target != defaultVariant) {
                return RoutineVariantAdvice(
                    routine = routine,
                    suggested = target,
                    reasons = upscaleReasons,
                    defaultMinutes = defaultMinutes,
                    suggestedMinutes = routine.minutesFor(target),
                )
            }
        }

        return RoutineVariantAdvice(routine, defaultVariant, emptyList(), defaultMinutes, defaultMinutes)
    }

    private fun collectDownscaleReasons(
        routine: RoutinePlanCandidate,
        profile: DayProfile,
        situation: DaySituation,
        overloadMinutes: Int,
        freeMinutes: Int,
        defaultMinutes: Int?,
    ): List<RoutineVariantReason> =
        buildList {
            if (overloadMinutes > 0) add(RoutineVariantReason.OVERLOAD)
            if (situation.energy == Energy.LOW) add(RoutineVariantReason.LOW_ENERGY)
            when (profile) {
                DayProfile.RECOVERY -> add(RoutineVariantReason.PROFILE_RECOVERY)
                DayProfile.LOW_TIME -> add(RoutineVariantReason.PROFILE_LOW_TIME)
                DayProfile.FREE -> add(RoutineVariantReason.PROFILE_FREE)
                DayProfile.TRAVEL -> add(RoutineVariantReason.PROFILE_TRAVEL)
                DayProfile.NORMAL, DayProfile.STUDY, DayProfile.WORKOUT -> Unit
            }
            if (routine.preferredMinute == null && defaultMinutes != null && defaultMinutes > freeMinutes) {
                add(RoutineVariantReason.LOW_FREE_TIME)
            }
        }

    private fun collectUpscaleReasons(
        routine: RoutinePlanCandidate,
        profile: DayProfile,
        situation: DaySituation,
    ): List<RoutineVariantReason> =
        buildList {
            when {
                profile == DayProfile.STUDY && routine.kind == KIND_STUDY -> {
                    add(RoutineVariantReason.PROFILE_STUDY)
                }

                profile == DayProfile.WORKOUT && routine.kind == KIND_WORKOUT -> {
                    add(
                        RoutineVariantReason.PROFILE_WORKOUT,
                    )
                }
            }
            if (situation.energy == Energy.HIGH) add(RoutineVariantReason.HIGH_ENERGY)
        }

    private fun pickShorterVariant(
        routine: RoutinePlanCandidate,
        available: Set<RoutineVariant>,
        defaultVariant: RoutineVariant,
        defaultMinutes: Int?,
        requireStrictlyShorterTime: Boolean,
    ): RoutineVariant? {
        val candidates =
            RoutineVariant.entries
                .filter { it.ordinal < defaultVariant.ordinal && it in available }
                .sortedBy { it.ordinal }
        for (variant in candidates) {
            val variantMinutes = routine.minutesFor(variant)
            if (!requireStrictlyShorterTime) return variant
            if (variantMinutes != null && defaultMinutes != null && variantMinutes < defaultMinutes) {
                return variant
            }
        }
        return null
    }

    private fun pickLongerVariant(
        routine: RoutinePlanCandidate,
        available: Set<RoutineVariant>,
        defaultVariant: RoutineVariant,
        defaultMinutes: Int?,
        freeMinutes: Int,
    ): RoutineVariant? {
        val candidates =
            RoutineVariant.entries
                .filter { it.ordinal > defaultVariant.ordinal && it in available }
                .sortedByDescending { it.ordinal }
        for (variant in candidates) {
            val variantMinutes = routine.minutesFor(variant)
            val extraNeeded =
                if (variantMinutes != null && defaultMinutes != null) {
                    (variantMinutes - defaultMinutes).coerceAtLeast(0)
                } else {
                    variantMinutes ?: 0
                }
            if (extraNeeded <= freeMinutes) return variant
        }
        return null
    }

    private const val KIND_STUDY = "STUDY"
    private const val KIND_WORKOUT = "WORKOUT"
}
