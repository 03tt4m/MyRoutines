package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.state_ARCHIVED
import it.matteopinna.myroutines.feature.tasks.resources.state_BLOCKED
import it.matteopinna.myroutines.feature.tasks.resources.state_CANCELLED
import it.matteopinna.myroutines.feature.tasks.resources.state_COMPLETED
import it.matteopinna.myroutines.feature.tasks.resources.state_DELEGATED
import it.matteopinna.myroutines.feature.tasks.resources.state_IN_PROGRESS
import it.matteopinna.myroutines.feature.tasks.resources.state_PLANNED
import it.matteopinna.myroutines.feature.tasks.resources.state_SUSPENDED
import it.matteopinna.myroutines.feature.tasks.resources.state_TODO
import it.matteopinna.myroutines.feature.tasks.resources.state_WAITING
import org.jetbrains.compose.resources.StringResource

internal fun TaskState.label(): StringResource =
    when (this) {
        TaskState.TODO -> Res.string.state_TODO
        TaskState.PLANNED -> Res.string.state_PLANNED
        TaskState.IN_PROGRESS -> Res.string.state_IN_PROGRESS
        TaskState.WAITING -> Res.string.state_WAITING
        TaskState.BLOCKED -> Res.string.state_BLOCKED
        TaskState.DELEGATED -> Res.string.state_DELEGATED
        TaskState.SUSPENDED -> Res.string.state_SUSPENDED
        TaskState.COMPLETED -> Res.string.state_COMPLETED
        TaskState.CANCELLED -> Res.string.state_CANCELLED
        TaskState.ARCHIVED -> Res.string.state_ARCHIVED
    }
