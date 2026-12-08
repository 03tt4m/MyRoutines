package it.matteopinna.myroutines.feature.tasks.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TaskSizeTest {
    @Test
    fun aLongDurationDecidesTheSize() {
        assertEquals(TaskSize.TIMED, TaskSize.of(TaskSize.QUICK, 15))
        assertEquals(TaskSize.NORMAL, TaskSize.of(TaskSize.NORMAL, 14))
        assertEquals(TaskSize.QUICK, TaskSize.of(TaskSize.QUICK, 0))
        assertEquals(TaskSize.NORMAL, TaskSize.of(TaskSize.TIMED, null))
        assertEquals(TaskSize.TIMED, TaskDetails("a", estimateMinMinutes = 20).keptSize)
    }

    @Test
    fun choosingASizeKeepsTheDurationInStep() {
        assertEquals(DEFAULT_TIMED_MINUTES, TaskDetails("a").withSize(TaskSize.TIMED).estimateMinutes)
        assertEquals(90, TaskDetails("a", estimateMinutes = 90).withSize(TaskSize.TIMED).estimateMinutes)
        assertNull(TaskDetails("a", estimateMinutes = 90).withSize(TaskSize.QUICK).estimateMinutes)
        assertEquals(5, TaskDetails("a", estimateMinutes = 5).withSize(TaskSize.QUICK).estimateMinutes)
    }
}
