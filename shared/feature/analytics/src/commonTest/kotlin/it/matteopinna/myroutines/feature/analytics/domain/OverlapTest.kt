package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class OverlapTest {
    private fun record(id: String, from: Long, to: Long) =
        ActivityRecord(
            id = id,
            title = id,
            start = LocalDateTime(2026, 1, 1, 0, 0),
            durationMs = to - from,
            focus = false,
            interruptions = 0,
            outcome = ActivityOutcome.fromStorage("COMPLETED"),
            startMs = from,
            endMs = to,
        )

    @Test
    fun theFirstStartedKeepsTheOverlappedTime() {
        val counted =
            Overlap.countedOnce(
                listOf(record("b", 50, 150), record("a", 0, 100), record("c", 20, 40), record("d", 200, 260)),
            )
        assertEquals(listOf(50L, 100L, 0L, 60L), counted.map { it.durationMs })
    }
}
