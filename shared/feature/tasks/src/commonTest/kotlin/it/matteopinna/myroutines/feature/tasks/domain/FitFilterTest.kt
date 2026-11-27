package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Instant

class FitFilterTest {
    private fun task(id: String, context: WorkContext? = null, energy: Energy? = null) =
        Task(
            id = id,
            parentId = null,
            title = id,
            notes = "",
            state = TaskState.TODO,
            priority = Priority.NONE,
            asap = false,
            dueDate = null,
            hardDeadline = false,
            plannedDate = null,
            estimateMinutes = null,
            createdAt = Instant.fromEpochMilliseconds(0),
            completedAt = null,
            context = context,
            energy = energy,
        )

    private val tasks =
        listOf(
            task("home-low", WorkContext.HOME, Energy.LOW),
            task("home-high", WorkContext.HOME, Energy.HIGH),
            task("gym-high", WorkContext.GYM, Energy.HIGH),
            task("nothing"),
        )

    private fun FitFilter.shown() = tasks.filter(::includes).map { it.id }

    @Test
    fun emptyFilterShowsEverything() {
        assertFalse(FitFilter().isActive)
        assertEquals(tasks.map { it.id }, FitFilter().shown())
    }

    @Test
    fun contextAndEnergyNarrowTogether() {
        assertEquals(listOf("home-low", "home-high"), FitFilter(context = WorkContext.HOME).shown())
        assertEquals(listOf("home-high", "gym-high"), FitFilter(energy = Energy.HIGH).shown())
        assertEquals(listOf("home-high"), FitFilter(WorkContext.HOME, Energy.HIGH).shown())
    }

    @Test
    fun valuesNoTaskHasAreDropped() {
        val stale = FitFilter(WorkContext.LIBRARY, Energy.LOW).validFor(tasks)
        assertEquals(FitFilter(energy = Energy.LOW), stale)
    }
}
