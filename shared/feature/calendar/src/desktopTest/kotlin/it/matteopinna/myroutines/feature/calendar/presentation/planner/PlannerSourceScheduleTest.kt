package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedHours
import it.matteopinna.myroutines.feature.calendar.domain.planner.BlockedScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlannerSourceScheduleTest : PlannerViewModelFixture() {
    @Test
    fun movingATaskEarlierKeepsTheDayItWasMeantForAndUnschedulingClearsBoth() =
        runTest {
            val later = day.plus(DatePeriod(days = 3))
            val now = clock.now().toEpochMilliseconds()
            database.taskQueries.insert(
                "t",
                null,
                "t",
                "",
                "TODO",
                0,
                0,
                null,
                0,
                later.toString(),
                30,
                0,
                null,
                now,
                now,
                null,
                null,
                "TARGET",
                null,
                null,
            )

            source.planAt("t", day, 600)
            val moved = database.taskQueries.selectById("t").executeAsOne()
            assertEquals(day.toString() to later.toString(), moved.planned_date to moved.preferred_date)
            assertEquals(600, moved.planned_minute)

            source.planAt("t", null, null)
            val free = database.taskQueries.selectById("t").executeAsOne()
            assertNull(free.planned_date)
            assertNull(free.planned_minute)
        }

    @Test
    fun aDayOfItsOwnWinsAndAWiderChoiceReplacesIt() =
        runTest {
            val next = day.plus(DatePeriod(days = 1))
            source.setBlockedHours(day, listOf(780..840), BlockedScope.EVERY_DAY)
            source.setBlockedHours(day, listOf(600..660), BlockedScope.THIS_DAY)

            assertEquals(listOf(600..660), source.observeBlockedHours(day).first())
            assertEquals(listOf(780..840), source.observeBlockedHours(next).first())

            source.setBlockedHours(day, emptyList(), BlockedScope.EVERY_DAY)
            assertEquals(emptyList(), source.observeBlockedHours(day).first())
        }

    @Test
    fun aKeptFreeTimeKeepsItsNameAndAnOldValueStillReads() =
        runTest {
            source.setBlockedHours(
                day,
                listOf(720..840, 1080..1200),
                BlockedScope.EVERY_DAY,
                mapOf(720..840 to "Pausa pranzo"),
            )

            assertEquals(listOf(720..840, 1080..1200), source.observeBlockedHours(day).first())
            assertEquals(mapOf(720..840 to "Pausa pranzo"), source.observeBlockedNames(day).first())
            // A name never breaks the list, even with the separators in it.
            assertEquals(
                listOf(720..840),
                BlockedHours.decode(
                    BlockedHours.encode(
                        listOf(720..840),
                        mapOf(720..840 to "a,b~c"),
                    ),
                ),
            )
            assertEquals(listOf(600..660), BlockedHours.decode("600-660"))
        }
}
