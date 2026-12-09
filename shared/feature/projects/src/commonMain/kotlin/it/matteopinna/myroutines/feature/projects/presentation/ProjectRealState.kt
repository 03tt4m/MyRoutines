package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectState

/**
 * Where the project really stands: an active project whose tasks are all done counts as completed, and active
 * again as soon as a task is added or reopened. Pausing, cancelling and archiving stay a choice in "Modifica".
 */
internal fun Project.realState(): ProjectState =
    if (state == ProjectState.ACTIVE && progress.total > 0 && progress.done == progress.total) {
        ProjectState.COMPLETED
    } else {
        state
    }
