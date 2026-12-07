package it.matteopinna.myroutines.feature.routines.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CompletionRuleTest : RoutineEngineFixture() {
    @Test
    fun theOldRulesKeepTheirNamesAndTheNewOnesRoundTrip() {
        assertEquals("STEPS_AND_TIME", CompletionRule.STEPS_AND_TIME.storage)
        assertEquals("MANUAL", CompletionRule.MANUAL.storage)
        val any = CompletionRule(setOf(Criterion.TIME, Criterion.RESULT), anyOf = true)
        assertEquals("ANY:TIME+RESULT", any.storage)
        assertEquals(any, CompletionRule.fromStorage(any.storage))
        // Unreadable values fall back to the steps rule.
        assertEquals(CompletionRule.STEPS, CompletionRule.fromStorage("ALL:"))
        assertEquals(CompletionRule.STEPS, CompletionRule.fromStorage("boh"))
        // One criterion only: "all" and "one" are the same rule.
        assertEquals("TIME", any.toggle(Criterion.RESULT).storage)
    }

    @Test
    fun quantityAndResultDecideCompletedOrPartial() {
        val steps = listOf(runStep("a", "s1"))
        val both = CompletionRule(setOf(Criterion.QUANTITY, Criterion.RESULT))
        val routine = Routine(id = "r", title = "Studio", completion = both, targetQuantity = 10)
        val nothing = run(steps).verdict(routine, start)
        assertEquals(RunState.PARTIAL, nothing.state)
        assertEquals(10, nothing.missingQuantity)
        assertEquals(true, nothing.missingResult)

        val enough = RunDeclaration(quantity = 10)
        assertEquals(RunState.PARTIAL, run(steps).verdict(routine, start, enough).state)
        val any = routine.copy(completion = both.copy(anyOf = true))
        assertEquals(RunState.COMPLETED, run(steps).verdict(any, start, enough).state)
        val all = enough.copy(resultReached = true)
        assertEquals(RunState.COMPLETED, run(steps).verdict(routine, start, all).state)
    }
}
