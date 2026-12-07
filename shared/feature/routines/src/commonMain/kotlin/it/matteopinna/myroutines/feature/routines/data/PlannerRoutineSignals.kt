package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineSignals
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.routine.asRules
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleGraph
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.routines.domain.RoutineInsights
import it.matteopinna.myroutines.feature.routines.domain.RoutineRepository
import it.matteopinna.myroutines.feature.routines.domain.RunRepository
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Streaks
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.time.Clock

private const val HISTORY_DAYS = 400

/**
 * Exposes planned routines and their habitual/estimated variant durations to the Planner without
 * coupling `feature/calendar` to `feature/routines` (ADR 0002).
 */
internal class PlannerRoutineSignals(
    private val routines: RoutineRepository,
    private val runs: RunRepository,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : RoutineSignals {
    override fun observePlannedOn(day: LocalDate, context: RuleContext): Flow<List<RoutinePlanCandidate>> {
        val today = clock.today(zones.current())
        return combine(
            routines.observeAll(),
            runs.observeActive(),
            runs.observeSince(today.minus(DatePeriod(days = HISTORY_DAYS))),
        ) { all, active, history ->
            val byRoutine = history.groupBy { it.routineId }
            // Routines completed on the day, for "completed routine" trigger conditions.
            val completed =
                all.mapNotNullTo(mutableSetOf()) { routine ->
                    val outcome = Streaks.dayOutcomes(byRoutine[routine.id].orEmpty())[day]
                    routine.id.takeIf { outcome == RunState.COMPLETED || outcome == RunState.PARTIAL }
                }
            val dayContext = context.copy(completed = completed)
            // A routine in a trigger cycle can never fire first: it falls back to its schedule (spec §4).
            val cyclic = RuleGraph.cyclicIds(all.associate { it.id to it.trigger }.asRules())
            all.mapNotNull { routine ->
                val activeRun = active.firstOrNull { it.routineId == routine.id && (it.day == day || day == today) }
                val planned =
                    if (routine.id in cyclic) routine.schedule.isPlannedOn(day) else routine.isDueOn(day, dayContext)
                if (!planned && activeRun == null) return@mapNotNull null

                val past = byRoutine[routine.id].orEmpty()
                val dayOutcome = Streaks.dayOutcomes(past)[day]
                val doneOnDay =
                    dayOutcome == RunState.COMPLETED ||
                        dayOutcome == RunState.PARTIAL ||
                        dayOutcome == RunState.SKIPPED
                val variants =
                    buildMap {
                        Variant.BASE.forEach { variant ->
                            if (routine.stepsFor(variant).any { !it.isPhase }) {
                                val minutes = RoutineInsights.usualMinutes(past, variant) ?: routine.minutesFor(variant)
                                put(variant.toCore(), minutes)
                            }
                        }
                    }
                RoutinePlanCandidate(
                    routineId = routine.id,
                    title = routine.title,
                    kind = routine.kind.name,
                    preferredMinute = routine.preferredTime?.let { it.hour * MINUTES_PER_HOUR + it.minute },
                    defaultVariant = routine.defaultVariant.toCore(),
                    variants = variants,
                    activeRunId = activeRun?.id,
                    // The Planner knows only the three base versions; a custom one shows as none of them.
                    activeVariant = activeRun?.variant?.takeUnless { it.isCustom }?.toCore(),
                    doneOnDay = doneOnDay,
                )
            }
        }.distinctUntilChanged()
    }

    override suspend fun start(routineId: String, variant: RoutineVariant): Outcome<String> =
        runs.start(routineId, variant.toDomain())

    private fun Variant.toCore(): RoutineVariant =
        when (this) {
            Variant.SHORT -> RoutineVariant.SHORT
            Variant.STANDARD -> RoutineVariant.STANDARD
            Variant.FULL -> RoutineVariant.FULL
            else -> RoutineVariant.STANDARD
        }

    private fun RoutineVariant.toDomain(): Variant =
        when (this) {
            RoutineVariant.SHORT -> Variant.SHORT
            RoutineVariant.STANDARD -> Variant.STANDARD
            RoutineVariant.FULL -> Variant.FULL
        }

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}
