package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PointsTest {
    private val today = LocalDate(2026, 3, 10)

    private fun data(runs: List<RoutineRunRecord>) =
        AnalyticsData(
            activities = emptyList(),
            interruptions = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            runs = runs,
            reviews = emptyList(),
            goalEvents = emptyList(),
            milestones = emptyList(),
            activeGoals = 0,
        )

    @Test
    fun levelsAndDaysInARowCountFromYesterdayToo() {
        assertEquals(Points(0, 1, 100, 0), Points.of(data(emptyList()), today))
        val runs = (1..8).map { RoutineRunRecord("r", "R", LocalDate(2026, 3, 10 - it), RunState.COMPLETED) }
        assertEquals(Points(120, 2, 280, 8), Points.of(data(runs), today))
    }
}
