package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.task.ForecastTask
import it.matteopinna.myroutines.core.task.TaskForecast
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.ItemType
import it.matteopinna.myroutines.feature.calendar.domain.isMovable
import it.matteopinna.myroutines.feature.calendar.domain.isResizable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ForecastItemsTest : SqlCalendarRepositoriesFixture() {
    private val coming =
        ForecastTask(
            recurrenceId = "series",
            day = LocalDate(2027, 3, 28),
            title = "Palestra",
            planned = true,
            minute = 23 * 60 + 50,
            durationMinutes = 30,
            quick = false,
            hardDeadline = false,
            color = 0,
        )

    private suspend fun itemsOf(task: ForecastTask) =
        SqlCalendarFeed(database, dispatchers, google, clock, TaskForecast { _, _ -> flowOf(listOf(task)) })
            .observe(task.day, task.day, rome)
            .first()

    @Test
    fun aTimedRepetitionTakesPlanTimeAndCanBeMoved() =
        runTest {
            val item = itemsOf(coming).single()

            assertEquals(ItemRef.TaskForecast("series", coming.day), item.ref)
            assertEquals(ItemType.PLANNED_TASK, item.type)
            assertEquals(LocalDateTime(2027, 3, 28, 23, 50), item.start)
            assertEquals(LocalDateTime(2027, 3, 29, 0, 20), item.end)
            assertTrue(item.recurring && item.takesPlanTime)
            assertTrue(item.isMovable && item.isResizable)
            assertFalse(item.done)
        }

    @Test
    fun onlyAQuickRepetitionWithoutAPlaceCanSitOverEvents() =
        runTest {
            assertFalse(itemsOf(coming).single().overlapsFreely)
            assertTrue(itemsOf(coming.copy(quick = true)).single().overlapsFreely)
            assertFalse(itemsOf(coming.copy(quick = true, hasPlace = true)).single().overlapsFreely)
        }

    @Test
    fun aRepetitionOfADeadlineIsAnAllDayMark() =
        runTest {
            val item = itemsOf(coming.copy(planned = false, minute = null, hardDeadline = true)).single()

            assertEquals(ItemType.DEADLINE, item.type)
            assertTrue(item.allDay && item.hardDeadline)
            assertFalse(item.takesPlanTime || item.isMovable)
        }
}
