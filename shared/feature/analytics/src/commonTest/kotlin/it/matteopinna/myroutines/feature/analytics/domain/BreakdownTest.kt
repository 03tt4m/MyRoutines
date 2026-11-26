package it.matteopinna.myroutines.feature.analytics.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BreakdownTest {
    private val minute = 60_000L
    private val work = Group("c1", "Lavoro", 1)
    private val study = Group("c2", "Studio", 2)
    private val projectA = Group("p1", "Tesi", 3)

    private fun activity(
        id: String,
        minutes: Int,
        category: Group?,
        project: Group? = null,
        taskId: String? = null,
        title: String = "Attività",
    ) = ActivityRecord(
        id = id,
        title = title,
        start = LocalDateTime(2026, 11, 23, 9, 0),
        durationMs = minutes * minute,
        focus = true,
        interruptions = 0,
        outcome = ActivityOutcome.COMPLETED,
        taskId = taskId,
        taskTitle = taskId?.let { "Task $it" },
        project = project,
        category = category,
    )

    private val all =
        listOf(
            activity("1", 60, work),
            activity("2", 30, study, projectA, taskId = "t1"),
            activity("3", 30, study, projectA, taskId = "t1"),
            activity("4", 70, study, projectA, taskId = "t2"),
            activity("5", 20, null, title = "Giro"),
        )

    @Test
    fun firstLevelGroupsByCategoryAndSortsByTime() {
        val slices = Breakdown.slices(all, DrillPath())
        assertEquals(listOf("Studio", "Lavoro", null), slices.map { it.name })
        assertEquals(130 * minute, slices.first().durationMs)
        assertEquals(3, slices.first().sessions)
        assertTrue(slices.sumOf { it.sharePercent } in 97..100)
    }

    @Test
    fun drillingNarrowsEveryLevel() {
        var path = DrillPath()
        path = path.select(Breakdown.slices(all, path).first { it.name == "Studio" })
        assertEquals(Level.PROJECT, path.level)

        path = path.select(Breakdown.slices(all, path).single())
        assertEquals(Level.ITEM, path.level)
        val items = Breakdown.slices(all, path)
        assertEquals(listOf("Task t2", "Task t1"), items.map { it.name })

        path = path.select(items.first { it.name == "Task t1" })
        assertEquals(Level.SESSION, path.level)
        assertEquals(2, Breakdown.slices(all, path).size)
    }

    @Test
    fun backGoesUpOneLevelAtATime() {
        val category = Breakdown.slices(all, DrillPath()).first()
        val path = DrillPath().select(category)
        assertEquals(Level.CATEGORY, path.back().level)
        assertEquals(Level.CATEGORY, DrillPath().back().level)
    }

    @Test
    fun activitiesWithoutTaskGroupByTitle() {
        val path = DrillPath(category = Slice("", null, null, 0, 0, 0), project = Slice("", null, null, 0, 0, 0))
        val items = Breakdown.slices(all, path)
        assertEquals(1, items.size)
        assertEquals("Giro", items.single().name)
    }
}
