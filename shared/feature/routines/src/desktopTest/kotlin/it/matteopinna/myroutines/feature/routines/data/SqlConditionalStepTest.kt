package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.database.ledger.ActivityLedger
import it.matteopinna.myroutines.feature.routines.domain.Requirement
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.StepState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Conditional steps (ADR 0022). */
class SqlConditionalStepTest : SqlRoutineRepositoriesFixture() {
    private var energy: Energy? = null

    private val sensing =
        SqlRunRepository(
            database,
            outbox,
            payloads,
            ActivityLedger(database, outbox, ids, clock),
            routines,
            ids,
            clock,
            SystemZoneProvider,
            dispatchers,
            object : RuleContextProvider {
                override fun energy(): Energy? = this@SqlConditionalStepTest.energy
            },
        )

    private val whenTired =
        RoutineStep(
            "new-9",
            "Allungamenti",
            requirement = Requirement.CONDITIONAL,
            condition = RoutineTrigger(conditions = listOf(RuleCondition.EnergyIs(Energy.LOW))),
        )

    private suspend fun start(): String {
        val id = assertIs<Outcome.Success<String>>(routines.save(template.copy(steps = listOf(whenTired)))).value
        return assertIs<Outcome.Success<String>>(sensing.start(id, Variant.STANDARD)).value
    }

    private suspend fun step(runId: String) =
        sensing
            .observe(runId)
            .first()!!
            .steps
            .single()

    @Test
    fun aStepWhoseConditionDoesNotHoldComesInSkippedAndDoesNotBlock() =
        runTest {
            val runId = start()

            assertTrue(step(runId).notNeeded)
            assertEquals(RunState.COMPLETED, assertIs<Outcome.Success<RunState>>(sensing.finish(runId, "")).value)
        }

    @Test
    fun aStepWhoseConditionHoldsIsMandatory() =
        runTest {
            energy = Energy.LOW
            val runId = start()

            assertEquals(StepState.PENDING, step(runId).state)
            assertEquals(Requirement.CONDITIONAL, step(runId).requirement)
            assertEquals(RunState.PARTIAL, assertIs<Outcome.Success<RunState>>(sensing.finish(runId, "")).value)
        }

    @Test
    fun doingASkippedConditionalStepAnywayCounts() =
        runTest {
            val runId = start()

            sensing.setStep(runId, step(runId).id, StepState.DONE)

            assertEquals(StepState.DONE, step(runId).state)
            assertFalse(step(runId).notNeeded)
        }

    @Test
    fun theConditionIsStoredAndAnEmptyOneIsRefused() =
        runTest {
            val id = assertIs<Outcome.Success<String>>(routines.save(template.copy(steps = listOf(whenTired)))).value
            assertEquals(
                whenTired.condition,
                routines
                    .observe(id)
                    .first()!!
                    .steps
                    .single()
                    .condition,
            )

            val empty = routines.save(template.copy(steps = listOf(whenTired.copy(condition = RoutineTrigger()))))

            assertEquals("condition", assertIs<AppError.Validation>(assertIs<Outcome.Failure>(empty).error).field)
        }
}
