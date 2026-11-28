package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.routine.daysFromBits
import it.matteopinna.myroutines.core.routine.toBits
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Instant

class RoutineDomainTest {
    private val routine =
        Routine(
            id = "r",
            title = "Mattina",
            steps =
                listOf(
                    RoutineStep("p1", "Bagno", isPhase = true),
                    RoutineStep("s1", "Doccia", minutes = 10),
                    RoutineStep("s2", "Skincare", minutes = 5, variants = setOf(Variant.FULL)),
                    RoutineStep("p2", "Extra", isPhase = true),
                    RoutineStep("s3", "Stretching", minutes = 15, variants = setOf(Variant.FULL)),
                ),
        )

    @Test
    fun variantsKeepOnlyTheirStepsAndPhasesWithContent() {
        assertEquals(listOf("p1", "s1"), routine.stepsFor(Variant.SHORT).map { it.id })
        assertEquals(listOf("p1", "s1", "s2", "p2", "s3"), routine.stepsFor(Variant.FULL).map { it.id })
        assertEquals(10, routine.minutesFor(Variant.STANDARD))
        assertEquals(30, routine.minutesFor(Variant.FULL))
    }

    @Test
    fun minutesAreUnknownWhenAStepHasNoEstimate() {
        val withUnknown = routine.copy(steps = routine.steps + RoutineStep("s4", "Colazione"))
        assertNull(withUnknown.minutesFor(Variant.STANDARD))
    }

    @Test
    fun daysRoundTripThroughStorageBits() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY)
        assertEquals(days, daysFromBits(days.toBits()))
        assertEquals(
            setOf(Variant.SHORT, Variant.FULL),
            Variant.fromBits(Variant.toBits(setOf(Variant.SHORT, Variant.FULL))),
        )
    }
}

class StreakTest {
    // 2026-11-23 is a Monday.
    private val monday = LocalDate(2026, 11, 23)
    private val weekdays = DayOfWeek.entries.take(5).toSet()

    private fun day(offset: Int) = monday.plus(DatePeriod(days = offset))

    @Test
    fun weekendDaysAreNotMissedForAWeekdayRoutine() {
        // Mon..Fri of the previous week and Monday today, nothing at the weekend.
        val outcomes = (-7..-3).associate { day(it) to RunState.COMPLETED } + (day(0) to RunState.COMPLETED)
        val streak = Streaks.compute({ it.dayOfWeek in weekdays }, outcomes, today = day(0), since = day(-7))
        assertEquals(6, streak.current)
        assertEquals(6, streak.best)
        // The last 7 days are Tuesday to Monday: 4 weekdays last week plus today.
        assertEquals(5, streak.lastWeek)
    }

    @Test
    fun todayNotDoneYetDoesNotBreakTheStreak() {
        val outcomes = mapOf(day(-3) to RunState.COMPLETED, day(-4) to RunState.PARTIAL)
        // Today is Monday day(0); Friday day(-3) and Thursday day(-4) are done.
        assertEquals(
            2,
            Streaks.compute({ it.dayOfWeek in weekdays }, outcomes, today = day(0), since = day(-4)).current,
        )
    }

    @Test
    fun skippedDayIsNeutralAndMissedDayBreaks() {
        val all = DayOfWeek.entries.toSet()
        val outcomes =
            mapOf(
                day(0) to RunState.COMPLETED,
                day(-1) to RunState.SKIPPED,
                day(-2) to RunState.COMPLETED,
                // day(-3) missed
                day(-4) to RunState.COMPLETED,
                day(-5) to RunState.COMPLETED,
                day(-6) to RunState.COMPLETED,
            )
        val streak = Streaks.compute({ it.dayOfWeek in all }, outcomes, today = day(0), since = day(-6))
        assertEquals(2, streak.current)
        assertEquals(3, streak.best)
    }

    @Test
    fun bestOutcomeOfADayWins() {
        val run = { id: String, state: RunState ->
            RoutineRun(
                id,
                "r",
                "x",
                Variant.STANDARD,
                RunSource.PLANNED,
                day(0),
                state,
                Instant.DISTANT_PAST,
                null,
                null,
                Duration.ZERO,
                "",
                emptyList(),
            )
        }
        val outcomes = Streaks.dayOutcomes(listOf(run("a", RunState.ABANDONED), run("b", RunState.COMPLETED)))
        assertEquals(RunState.COMPLETED, outcomes[day(0)])
    }
}
