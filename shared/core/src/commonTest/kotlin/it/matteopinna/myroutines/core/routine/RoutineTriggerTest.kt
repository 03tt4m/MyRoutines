package it.matteopinna.myroutines.core.routine

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContext
import it.matteopinna.myroutines.core.rule.RuleGraph
import it.matteopinna.myroutines.core.work.Energy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoutineTriggerTest {
    private val morning = LocalTime(9, 0)
    private val context =
        RuleContext(
            now = LocalTime(10, 30),
            profile = "RECOVERY",
            energy = Energy.LOW,
            completed = setOf("r1"),
        )

    @Test
    fun emptyTriggerNeverMatches() {
        assertFalse(RoutineTrigger().matches(context))
        assertTrue(RoutineTrigger().isEmpty)
    }

    @Test
    fun allModeRequiresEveryCondition() {
        val trigger =
            RoutineTrigger(
                mode = TriggerMode.ALL,
                conditions =
                    listOf(
                        RuleCondition.ProfileIs(setOf("RECOVERY", "LOW_TIME")),
                        RuleCondition.EnergyIs(Energy.LOW),
                    ),
            )
        assertTrue(trigger.matches(context))
        assertFalse(trigger.matches(context.copy(energy = Energy.HIGH)))
    }

    @Test
    fun anyModeRequiresOneCondition() {
        val trigger =
            RoutineTrigger(
                mode = TriggerMode.ANY,
                conditions =
                    listOf(
                        RuleCondition.EnergyIs(Energy.HIGH),
                        RuleCondition.Completed("r1"),
                    ),
            )
        assertTrue(trigger.matches(context))
        assertFalse(trigger.matches(context.copy(completed = emptySet())))
    }

    @Test
    fun profileAndEnergyMatchExactlyAndTolerateMissingSignals() {
        assertTrue(RuleCondition.ProfileIs(setOf("RECOVERY")).matches(context))
        assertFalse(RuleCondition.ProfileIs(setOf("NORMAL")).matches(context))
        assertFalse(RuleCondition.ProfileIs(setOf("RECOVERY")).matches(context.copy(profile = null)))
        assertTrue(RuleCondition.EnergyIs(Energy.LOW).matches(context))
        assertFalse(RuleCondition.EnergyIs(Energy.MEDIUM).matches(context))
        assertFalse(RuleCondition.EnergyIs(Energy.LOW).matches(context.copy(energy = null)))
    }

    @Test
    fun afterTimeIsInclusive() {
        val condition = RuleCondition.AfterTime(morning)
        assertTrue(condition.matches(context))
        assertTrue(condition.matches(context.copy(now = morning)))
        assertFalse(condition.matches(context.copy(now = LocalTime(8, 59))))
    }

    @Test
    fun referencedRoutineIdsCollectsCompletions() {
        val trigger =
            RoutineTrigger(
                conditions =
                    listOf(
                        RuleCondition.Completed("a"),
                        RuleCondition.EnergyIs(Energy.LOW),
                        RuleCondition.Completed("b"),
                    ),
            )
        assertEquals(setOf("a", "b"), trigger.referencedRoutineIds)
    }

    @Test
    fun selfReferenceIsRejectedByValidation() {
        val selfTrigger = RoutineTrigger(conditions = listOf(RuleCondition.Completed("r1")))
        val error = RoutineTrigger.validate(selfTrigger, "r1")
        assertTrue(error is AppError.Validation)
        assertNull(RoutineTrigger.validate(selfTrigger, "r2"))
        assertNull(RoutineTrigger.validate(RoutineTrigger(), "r1"))
    }

    @Test
    fun graphDetectsDirectAndIndirectCycles() {
        val selfLoop = mapOf("a" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("a"))))
        assertEquals("a", RuleGraph.findCycle(selfLoop.asRules()))
        assertTrue(RuleGraph.hasCycle(selfLoop.asRules()))

        val twoNodes =
            mapOf(
                "a" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("b"))),
                "b" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("a"))),
            )
        assertTrue(RuleGraph.hasCycle(twoNodes.asRules()))

        val acyclic =
            mapOf(
                "a" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("b"))),
                "b" to RoutineTrigger(conditions = listOf(RuleCondition.EnergyIs(Energy.HIGH))),
                "c" to RoutineTrigger(),
            )
        assertNull(RuleGraph.findCycle(acyclic.asRules()))
        assertFalse(RuleGraph.hasCycle(acyclic.asRules()))
    }

    private fun RuleCondition.matches(ctx: RuleContext): Boolean =
        RoutineTrigger(conditions = listOf(this)).matches(ctx)

    @Test
    fun triggerRoundTripsThroughStorage() {
        val trigger =
            RoutineTrigger(
                mode = TriggerMode.ANY,
                conditions =
                    listOf(
                        RuleCondition.ProfileIs(setOf("RECOVERY", "LOW_TIME")),
                        RuleCondition.EnergyIs(Energy.HIGH),
                        RuleCondition.Completed("r-1"),
                        RuleCondition.AfterTime(LocalTime(7, 5)),
                    ),
            )
        assertEquals(trigger, RoutineTrigger.fromStorage(trigger.storedMode(), trigger.storedConditions()))
        // No trigger, or an empty one, reads back as an empty trigger.
        assertEquals(RoutineTrigger(), RoutineTrigger.fromStorage(null, null))
        assertEquals(RoutineTrigger(), RoutineTrigger.fromStorage("ALL", ""))
    }

    @Test
    fun cyclicIdsCollectsEveryRoutineInTheCycle() {
        val triggers =
            mapOf(
                "a" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("b"))),
                "b" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("a"))),
                // c depends on a but a does not depend on c, so c is not in a cycle.
                "c" to RoutineTrigger(conditions = listOf(RuleCondition.Completed("a"))),
                "d" to RoutineTrigger(),
            )
        assertEquals(setOf("a", "b"), RuleGraph.cyclicIds(triggers.asRules()))
    }

    @Test
    fun profilesListMatchesTheDayProfiles() {
        assertEquals(
            listOf("NORMAL", "STUDY", "WORKOUT", "FREE", "RECOVERY", "LOW_TIME", "TRAVEL"),
            RoutineTriggerProfiles.ALL,
        )
    }

    @Test
    fun placeAndCalendarConditionsMatchTheContext() {
        val day = LocalDate(2026, 11, 2)
        assertTrue(RuleCondition.PlaceIs(setOf("HOME")).matches(context.copy(places = setOf("HOME"))))
        assertFalse(RuleCondition.PlaceIs(setOf("GYM")).matches(context.copy(places = setOf("HOME"))))
        assertTrue(RuleCondition.CalendarEventOn(day).matches(context.copy(today = day, calendarDays = setOf(day))))
        assertFalse(RuleCondition.CalendarEventOn(day).matches(context.copy(today = day, calendarDays = emptySet())))
    }

    @Test
    fun storedConditionsRoundTripThroughRuleNode() {
        val trigger =
            RoutineTrigger(
                mode = TriggerMode.ANY,
                conditions =
                    listOf(
                        RuleCondition.ProfileIs(setOf("RECOVERY")),
                        RuleCondition.AfterTime(LocalTime(9, 0)),
                    ),
            )
        val restored = RoutineTrigger.fromStorage(trigger.storedMode(), trigger.storedConditions())
        assertEquals(TriggerMode.ANY, restored.mode)
        assertEquals(trigger.conditions, restored.conditions)
        assertTrue(RoutineTrigger.fromStorage("ALL", "").isEmpty)
    }
}
