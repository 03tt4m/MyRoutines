package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.domain.MilestoneSource
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The milestones the draft can point to: the open ones of its project and the one already chosen. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun MilestoneSource.followDraft(draft: Flow<TaskDetails?>): Flow<List<ProjectMilestone>> =
    draft
        .map { it?.projectId to it?.milestoneId }
        .distinctUntilChanged()
        .flatMapLatest { (projectId, chosen) ->
            if (projectId == null) {
                flowOf(emptyList())
            } else {
                observeMilestones(projectId).map { list -> list.filter { !it.isReached || it.id == chosen } }
            }
        }
