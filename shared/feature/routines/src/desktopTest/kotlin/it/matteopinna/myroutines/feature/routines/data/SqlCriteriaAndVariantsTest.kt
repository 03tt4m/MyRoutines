package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.routines.domain.CompletionRule
import it.matteopinna.myroutines.feature.routines.domain.Criterion
import it.matteopinna.myroutines.feature.routines.domain.RunDeclaration
import it.matteopinna.myroutines.feature.routines.domain.RunState
import it.matteopinna.myroutines.feature.routines.domain.Variant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SqlCriteriaAndVariantsTest : SqlRoutineRepositoriesFixture() {
    @Test
    fun quantityAndResultAreSavedWithTheRoutineAndTheRun() =
        runTest {
            val rule = CompletionRule(setOf(Criterion.QUANTITY, Criterion.RESULT), anyOf = true)
            val id =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        template.copy(
                            completion = rule,
                            targetQuantity = 20,
                            quantityUnit = "pagine",
                            resultGoal = "x",
                        ),
                    ),
                ).value
            val routine = routines.observe(id).first()!!
            assertEquals(rule, routine.completion)
            assertEquals(20, routine.targetQuantity)
            assertEquals("pagine", routine.quantityUnit)

            val runId = started(routine)
            val declared = RunDeclaration(quantity = 25, resultReached = false)
            val state = assertIs<Outcome.Success<RunState>>(runs.finish(runId, "", declared)).value
            assertEquals(RunState.COMPLETED, state)
            assertEquals(declared, runs.observe(runId).first()!!.declared)
        }

    @Test
    fun aCustomVariantKeepsItsNameAndItsSteps() =
        runTest {
            val withVariant = template.addingVariant("Viaggio")!!
            val first = withVariant.steps.first { !it.isPhase }
            val steps =
                withVariant.steps.map {
                    if (it ==
                        first
                    ) {
                        it
                    } else {
                        it.copy(variants = it.variants - Variant.CUSTOM_1)
                    }
                }
            val id = assertIs<Outcome.Success<String>>(routines.save(withVariant.copy(steps = steps))).value
            val routine = routines.observe(id).first()!!
            assertEquals(mapOf(Variant.CUSTOM_1 to "Viaggio"), routine.variantNames)
            assertEquals(Variant.BASE + Variant.CUSTOM_1, routine.variants)

            val run = runs.observe(started(routine, Variant.CUSTOM_1)).first()!!
            assertEquals(Variant.CUSTOM_1, run.variant)
            assertEquals(listOf(first.title), run.steps.filterNot { it.isPhase }.map { it.title })
        }
}
