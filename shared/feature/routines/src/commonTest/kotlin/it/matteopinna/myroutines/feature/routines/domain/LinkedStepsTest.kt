package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleCondition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkedStepsTest {
    private val source =
        Routine(
            id = "s",
            title = "Mattina",
            version = 2,
            steps = listOf(RoutineStep("a", "Doccia"), RoutineStep("b", "Colazione")),
        )

    private fun copy(steps: List<RoutineStep>, dropped: Set<String> = emptySet(), version: Long = 1) =
        Routine(id = "c", title = "Domenica", steps = steps, link = RoutineLink("s", version, dropped = dropped))

    private val inherited =
        listOf(RoutineStep("c-a", "Doccia", sourceStepId = "a"), RoutineStep("c-b", "Colazione", sourceStepId = "b"))

    @Test
    fun inheritedStepsTakeTheContentAndOrderOfTheSourceAndKeepTheirIds() {
        val changed = source.copy(steps = listOf(RoutineStep("b", "Colazione lenta"), RoutineStep("a", "Doccia")))

        val merged = LinkedSteps.merge(changed, copy(inherited))

        assertEquals(listOf("c-b", "c-a"), merged.map { it.id })
        assertEquals("Colazione lenta", merged.first().title)
    }

    @Test
    fun ownStepsStayAfterTheStepTheyFollowed() {
        val own = RoutineStep("mine", "Giornale")
        val first = RoutineStep("top", "Sveglia")
        val steps = listOf(first, inherited[0], own, inherited[1])
        val changed = source.copy(steps = source.steps + RoutineStep("z", "Denti"))

        val merged = LinkedSteps.merge(changed, copy(steps))

        assertEquals(listOf("top", "c-a", "mine", "c-b", RoutineStep.NEW_ID_PREFIX + "z"), merged.map { it.id })
    }

    @Test
    fun droppedStepsStayOutAndStepsGoneFromTheSourceGo() {
        val changed = source.copy(steps = listOf(source.steps[0]))

        assertEquals(listOf("c-a"), LinkedSteps.merge(changed, copy(inherited)).map { it.id })
        assertEquals(
            listOf("c-b"),
            LinkedSteps.merge(source, copy(listOf(inherited[1]), dropped = setOf("a"))).map { it.id },
        )
    }

    @Test
    fun anUpdateIsPendingOnlyForANewerSourceThatChangesSomething() {
        val renamed = source.copy(steps = listOf(source.steps[0].copy(title = "Bagno"), source.steps[1]))

        assertTrue(LinkedSteps.isPending(renamed, copy(inherited)))
        assertFalse(LinkedSteps.isPending(source, copy(inherited)))
        assertFalse(LinkedSteps.isPending(renamed, copy(inherited, version = 2)))
        assertFalse(LinkedSteps.isPending(renamed, LinkedSteps.keep(renamed, copy(inherited))))
        assertFalse(LinkedSteps.isPending(renamed, LinkedSteps.update(renamed, copy(inherited))))
    }

    @Test
    fun aCopyNeverEndsUpWaitingForItself() {
        val waiting =
            RoutineStep(
                "a",
                "Doccia",
                requirement = Requirement.CONDITIONAL,
                condition = RoutineTrigger(conditions = listOf(RuleCondition.Completed("c"))),
            )

        val merged = LinkedSteps.merge(source.copy(steps = listOf(waiting)), copy(inherited))

        assertTrue(merged.single().condition.isEmpty)
    }
}
