package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProjectFamilyTest {
    private val parent = Project(id = "p", name = "Casa")
    private val open = Project(id = "a", name = "Cucina", parentId = "p")
    private val closed = Project(id = "b", name = "Bagno", parentId = "p", state = ProjectState.COMPLETED)
    private val nothing = projectOverview(parent, emptyList(), LocalDate(2026, 12, 8))

    @Test
    fun theFamilyCountsItsSubprojects() {
        val family = projectFamily(listOf(parent, open, closed), listOf(emptyList(), emptyList(), emptyList()))

        assertEquals(2, family.subprojects)
        assertEquals(1, family.closedSubprojects)
        assertEquals(0, family.open + family.done)
    }

    @Test
    fun closingIsProposedOnlyWhenNothingIsLeft() {
        val done = nothing.copy(health = ProjectHealth.DONE)

        assertTrue(readyToClose(parent, done, listOf(closed)))
        assertFalse(readyToClose(parent, done, listOf(open, closed)))
        assertFalse(readyToClose(closed, done, emptyList()))
        assertFalse(readyToClose(parent, nothing, emptyList()))
    }
}
