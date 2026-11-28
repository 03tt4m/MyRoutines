package it.matteopinna.myroutines.feature.calendar.domain.planner

import it.matteopinna.myroutines.core.routine.RoutinePlanCandidate
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.work.Energy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoutineVariantAdvisorTest {
    private fun routine(
        kind: String = "MORNING",
        preferredMinute: Int? = 480,
        defaultVariant: RoutineVariant = RoutineVariant.STANDARD,
        variants: Map<RoutineVariant, Int?> =
            mapOf(
                RoutineVariant.SHORT to 10,
                RoutineVariant.STANDARD to 25,
                RoutineVariant.FULL to 45,
            ),
        activeRunId: String? = null,
        doneOnDay: Boolean = false,
    ) = RoutinePlanCandidate(
        routineId = "r1",
        title = "Mattina",
        kind = kind,
        preferredMinute = preferredMinute,
        defaultVariant = defaultVariant,
        variants = variants,
        activeRunId = activeRunId,
        doneOnDay = doneOnDay,
    )

    @Test
    fun normalDayWithoutOverloadKeepsDefault() {
        val advice =
            RoutineVariantAdvisor.advise(
                routine(),
                DayProfile.NORMAL,
                DaySituation.NONE,
                overloadMinutes = 0,
                freeMinutes = 120,
            )
        assertEquals(RoutineVariant.STANDARD, advice.suggested)
        assertFalse(advice.differsFromDefault)
        assertTrue(advice.reasons.isEmpty())
    }

    @Test
    fun overloadSuggestsShorterVariantWithSavedMinutes() {
        val advice =
            RoutineVariantAdvisor.advise(
                routine(),
                DayProfile.NORMAL,
                DaySituation.NONE,
                overloadMinutes = 20,
                freeMinutes = 60,
            )
        assertEquals(RoutineVariant.SHORT, advice.suggested)
        assertTrue(advice.differsFromDefault)
        assertEquals(15, advice.savedMinutes)
        assertEquals(listOf(RoutineVariantReason.OVERLOAD), advice.reasons)
    }

    @Test
    fun overloadAloneDoesNotSuggestShortIfItSavesNoTime() {
        val sameLength =
            routine(
                variants = mapOf(RoutineVariant.SHORT to 25, RoutineVariant.STANDARD to 25),
            )
        val advice =
            RoutineVariantAdvisor.advise(
                sameLength,
                DayProfile.NORMAL,
                DaySituation.NONE,
                overloadMinutes = 20,
                freeMinutes = 60,
            )
        assertEquals(RoutineVariant.STANDARD, advice.suggested)
        assertFalse(advice.differsFromDefault)
    }

    @Test
    fun lowEnergyAndRecoverySuggestShortEvenWithoutTimeEstimates() {
        val unestimated =
            routine(
                variants = mapOf(RoutineVariant.SHORT to null, RoutineVariant.STANDARD to null),
            )
        val advice =
            RoutineVariantAdvisor.advise(
                unestimated,
                DayProfile.RECOVERY,
                DaySituation(energy = Energy.LOW),
                overloadMinutes = 0,
                freeMinutes = 120,
            )
        assertEquals(RoutineVariant.SHORT, advice.suggested)
        assertTrue(advice.differsFromDefault)
        assertEquals(
            listOf(RoutineVariantReason.LOW_ENERGY, RoutineVariantReason.PROFILE_RECOVERY),
            advice.reasons,
        )
    }

    @Test
    fun highEnergyOrMatchingProfileSuggestsFullWhenThereIsRoom() {
        val workout = routine(kind = "WORKOUT")
        val advice =
            RoutineVariantAdvisor.advise(
                workout,
                DayProfile.WORKOUT,
                DaySituation(energy = Energy.HIGH),
                overloadMinutes = 0,
                freeMinutes = 60,
            )
        assertEquals(RoutineVariant.FULL, advice.suggested)
        assertTrue(advice.differsFromDefault)
        assertEquals(-20, advice.savedMinutes)
        assertEquals(
            listOf(RoutineVariantReason.PROFILE_WORKOUT, RoutineVariantReason.HIGH_ENERGY),
            advice.reasons,
        )
    }

    @Test
    fun overloadAndLowEnergyPreventSuggestingFull() {
        val workout = routine(kind = "WORKOUT")
        val overloaded =
            RoutineVariantAdvisor.advise(
                workout,
                DayProfile.WORKOUT,
                DaySituation(energy = Energy.HIGH),
                overloadMinutes = 15,
                freeMinutes = 60,
            )
        assertEquals(RoutineVariant.SHORT, overloaded.suggested)
        assertTrue(RoutineVariantReason.OVERLOAD in overloaded.reasons)

        val tired =
            RoutineVariantAdvisor.advise(
                workout,
                DayProfile.WORKOUT,
                DaySituation(energy = Energy.LOW),
                overloadMinutes = 0,
                freeMinutes = 180,
            )
        assertEquals(RoutineVariant.SHORT, tired.suggested)
        assertTrue(RoutineVariantReason.LOW_ENERGY in tired.reasons)
    }

    @Test
    fun activeOrDoneRoutineGetsNoVariantChangeSuggestion() {
        val running =
            RoutineVariantAdvisor.advise(
                routine(activeRunId = "run-1"),
                DayProfile.RECOVERY,
                DaySituation(energy = Energy.LOW),
                overloadMinutes = 30,
                freeMinutes = 10,
            )
        assertFalse(running.differsFromDefault)

        val done =
            RoutineVariantAdvisor.advise(
                routine(doneOnDay = true),
                DayProfile.RECOVERY,
                DaySituation(energy = Energy.LOW),
                overloadMinutes = 30,
                freeMinutes = 10,
            )
        assertFalse(done.differsFromDefault)
    }

    @Test
    fun unavailableShorterVariantIsSkipped() {
        val noShort =
            routine(
                defaultVariant = RoutineVariant.FULL,
                variants = mapOf(RoutineVariant.STANDARD to 20, RoutineVariant.FULL to 40),
            )
        val advice =
            RoutineVariantAdvisor.advise(
                noShort,
                DayProfile.LOW_TIME,
                DaySituation.NONE,
                overloadMinutes = 0,
                freeMinutes = 60,
            )
        assertEquals(RoutineVariant.STANDARD, advice.suggested)
        assertEquals(20, advice.savedMinutes)
    }
}
