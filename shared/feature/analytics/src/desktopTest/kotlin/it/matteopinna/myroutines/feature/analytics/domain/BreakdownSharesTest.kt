package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class BreakdownSharesTest {
    private val home = Group("p1", "Casa", 0)
    private val work = Group("p2", "Lavoro", 1)
    private val record =
        ActivityRecord(
            id = "a",
            title = "Mattina",
            start = LocalDateTime(2026, 12, 1, 8, 0),
            durationMs = 100,
            focus = false,
            interruptions = 0,
            outcome = ActivityOutcome.COMPLETED,
            shares =
                listOf(
                    Share(25, taskId = "t1", project = home),
                    Share(25, taskId = "t2", project = home),
                    Share(50, project = work),
                ),
        )

    @Test
    fun theBreakdownSplitsAnEntryWithoutCountingItTwice() {
        val projects = Breakdown.slices(listOf(record), DrillPath(category = Slice("", null, null, 0, 0, 0)))

        assertEquals(100, projects.sumOf { it.durationMs })
        val casa = projects.first { it.key == "p1" }
        assertEquals(50, casa.durationMs)
        assertEquals(1, casa.sessions)
    }

    @Test
    fun twoSharesOfAnEntryAreOneSession() {
        val path = DrillPath(Slice("", null, null, 0, 0, 0), Slice("p1", null, null, 0, 0, 0))
        val items = Breakdown.slices(listOf(record), path)

        assertEquals(2, items.size)
        val sessions = Breakdown.slices(listOf(record), path.select(items.first()))
        assertEquals(25, sessions.single().durationMs)
    }
}
