package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.feature.tasks.domain.Progress
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState
import kotlin.test.Test
import kotlin.test.assertEquals

class ProjectRealStateTest {
    private fun project(
        state: ProjectState,
        done: Int,
        total: Int,
    ) = Project(id = "p", name = "P", state = state, progress = Progress(done, total))

    @Test
    fun activeProjectWithAllTasksDoneCountsAsCompleted() {
        assertEquals(ProjectState.COMPLETED, project(ProjectState.ACTIVE, 3, 3).realState())
    }

    @Test
    fun projectWithOpenTasksOrNoTasksStaysActive() {
        assertEquals(ProjectState.ACTIVE, project(ProjectState.ACTIVE, 2, 3).realState())
        assertEquals(ProjectState.ACTIVE, project(ProjectState.ACTIVE, 0, 0).realState())
    }

    @Test
    fun chosenStatesAreKept() {
        assertEquals(ProjectState.ON_HOLD, project(ProjectState.ON_HOLD, 3, 3).realState())
        assertEquals(ProjectState.ARCHIVED, project(ProjectState.ARCHIVED, 1, 3).realState())
    }
}
