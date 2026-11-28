package it.matteopinna.myroutines.core.routine

import it.matteopinna.myroutines.core.error.AppError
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
        RoutineTriggerContext(
            now = LocalTime(10, 30),
            profile = "RECOVERY",
            energy = Energy.LOW,
            completedRoutineIds = setOf("r1"),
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
                        RoutineCondition.ProfileIs(setOf("RECOVERY", "LOW_TIME")),
                        RoutineCondition.EnergyIs(Energy.LOW),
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
                        RoutineCondition.EnergyIs(Energy.HIGH),
                        RoutineCondition.RoutineCompleted("r1"),
                    ),
            )
        assertTrue(trigger.matches(context))
        assertFalse(trigger.matches(context.copy(completedRoutineIds = emptySet())))
    }

    @Test
    fun profileAndEnergyMatchExactlyAndTolerateMissingSignals() {
        assertTrue(RoutineCondition.ProfileIs(setOf("RECOVERY")).matches(context))
        assertFalse(RoutineCondition.ProfileIs(setOf("NORMAL")).matches(context))
        assertFalse(RoutineCondition.ProfileIs(setOf("RECOVERY")).matches(context.copy(profile = null)))
        assertTrue(RoutineCondition.EnergyIs(Energy.LOW).matches(context))
        assertFalse(RoutineCondition.EnergyIs(Energy.MEDIUM).matches(context))
        assertFalse(RoutineCondition.EnergyIs(Energy.LOW).matches(context.copy(energy = null)))
    }

    @Test
    fun afterTimeIsInclusive() {
        val condition = RoutineCondition.AfterTime(morning)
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
                        RoutineCondition.RoutineCompleted("a"),
                        RoutineCondition.EnergyIs(Energy.LOW),
                        RoutineCondition.RoutineCompleted("b"),
                    ),
            )
        assertEquals(setOf("a", "b"), trigger.referencedRoutineIds)
    }

    @Test
    fun selfReferenceIsRejectedByValidation() {
        val selfTrigger = RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("r1")))
        val error = RoutineTrigger.validate(selfTrigger, "r1")
        assertTrue(error is AppError.Validation)
        assertNull(RoutineTrigger.validate(selfTrigger, "r2"))
        assertNull(RoutineTrigger.validate(RoutineTrigger(), "r1"))
    }

    @Test
    fun graphDetectsDirectAndIndirectCycles() {
        val selfLoop = mapOf("a" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("a"))))
        assertEquals("a", RoutineTriggerGraph.findCycle(selfLoop))
        assertTrue(RoutineTriggerGraph.hasCycle(selfLoop))

        val twoNodes =
            mapOf(
                "a" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("b"))),
                "b" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("a"))),
            )
        assertTrue(RoutineTriggerGraph.hasCycle(twoNodes))

        val acyclic =
            mapOf(
                "a" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("b"))),
                "b" to RoutineTrigger(conditions = listOf(RoutineCondition.EnergyIs(Energy.HIGH))),
                "c" to RoutineTrigger(),
            )
        assertNull(RoutineTriggerGraph.findCycle(acyclic))
        assertFalse(RoutineTriggerGraph.hasCycle(acyclic))
    }

    @Test
    fun triggerModeRoundTripsThroughStorage() {
        assertEquals(TriggerMode.ALL, TriggerMode.fromStorage(null))
        assertEquals(TriggerMode.ANY, TriggerMode.fromStorage("ANY"))
        assertEquals(TriggerMode.ALL, TriggerMode.fromStorage("ALL"))
    }

    private fun RoutineCondition.matches(ctx: RoutineTriggerContext): Boolean =
        RoutineTrigger(conditions = listOf(this)).matches(ctx)

    @Test
    fun triggerRoundTripsThroughStorage() {
        val trigger =
            RoutineTrigger(
                mode = TriggerMode.ANY,
                conditions =
                    listOf(
                        RoutineCondition.ProfileIs(setOf("RECOVERY", "LOW_TIME")),
                        RoutineCondition.EnergyIs(Energy.HIGH),
                        RoutineCondition.RoutineCompleted("r-1"),
                        RoutineCondition.AfterTime(LocalTime(7, 5)),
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
                "a" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("b"))),
                "b" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("a"))),
                // c depends on a but a does not depend on c, so c is not in a cycle.
                "c" to RoutineTrigger(conditions = listOf(RoutineCondition.RoutineCompleted("a"))),
                "d" to RoutineTrigger(),
            )
        assertEquals(setOf("a", "b"), RoutineTriggerGraph.cyclicIds(triggers))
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
        assertTrue(RoutineCondition.PlaceIs(setOf("HOME")).matches(context.copy(places = setOf("HOME"))))
        assertFalse(RoutineCondition.PlaceIs(setOf("GYM")).matches(context.copy(places = setOf("HOME"))))
        assertTrue(RoutineCondition.CalendarEventOn(day).matches(context.copy(today = day, calendarDays = setOf(day))))
        assertFalse(RoutineCondition.CalendarEventOn(day).matches(context.copy(today = day, calendarDays = emptySet())))
    }

    @Test
    fun storedConditionsRoundTripThroughRuleNode() {
        val trigger =
            RoutineTrigger(
                mode = TriggerMode.ANY,
                conditions =
                    listOf(
                        RoutineCondition.ProfileIs(setOf("RECOVERY")),
                        RoutineCondition.AfterTime(LocalTime(9, 0)),
                    ),
            )
        val restored = RoutineTrigger.fromStorage(trigger.storedMode(), trigger.storedConditions())
        assertEquals(TriggerMode.ANY, restored.mode)
        assertEquals(trigger.conditions, restored.conditions)
        assertTrue(RoutineTrigger.fromStorage("ALL", "").isEmpty)
    }
}
