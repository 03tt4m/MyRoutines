package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.designsystem.component.label
import it.matteopinna.myroutines.feature.tasks.domain.TaskSection
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.section_archived
import it.matteopinna.myroutines.feature.tasks.resources.section_asap
import it.matteopinna.myroutines.feature.tasks.resources.section_cancelled
import it.matteopinna.myroutines.feature.tasks.resources.section_completed
import it.matteopinna.myroutines.feature.tasks.resources.section_no_date
import it.matteopinna.myroutines.feature.tasks.resources.section_on_hold
import it.matteopinna.myroutines.feature.tasks.resources.section_overdue
import it.matteopinna.myroutines.feature.tasks.resources.section_to_review
import it.matteopinna.myroutines.feature.tasks.resources.section_today
import it.matteopinna.myroutines.feature.tasks.resources.section_upcoming
import it.matteopinna.myroutines.feature.tasks.resources.view_all
import it.matteopinna.myroutines.feature.tasks.resources.view_blocked
import it.matteopinna.myroutines.feature.tasks.resources.view_ready
import it.matteopinna.myroutines.feature.tasks.resources.view_waiting
import org.jetbrains.compose.resources.StringResource

internal fun TaskSection.label(): StringResource =
    when (this) {
        TaskSection.TO_REVIEW -> Res.string.section_to_review
        TaskSection.OVERDUE -> Res.string.section_overdue
        TaskSection.TODAY -> Res.string.section_today
        TaskSection.ASAP -> Res.string.section_asap
        TaskSection.UPCOMING -> Res.string.section_upcoming
        TaskSection.NO_DATE -> Res.string.section_no_date
        TaskSection.ON_HOLD -> Res.string.section_on_hold
        TaskSection.COMPLETED -> Res.string.section_completed
        TaskSection.CANCELLED -> Res.string.section_cancelled
        TaskSection.ARCHIVED -> Res.string.section_archived
    }

internal fun TaskView.label(): StringResource =
    when (this) {
        TaskView.ALL -> Res.string.view_all
        TaskView.READY -> Res.string.view_ready
        TaskView.WAITING -> Res.string.view_waiting
        TaskView.BLOCKED -> Res.string.view_blocked
    }
