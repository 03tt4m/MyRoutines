package it.matteopinna.myroutines.notifications.engine

import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType

fun ReminderTargetType.link(): LinkTarget =
    when (this) {
        ReminderTargetType.TASK -> LinkTarget.TASK
        ReminderTargetType.EVENT -> LinkTarget.EVENT
        ReminderTargetType.ROUTINE -> LinkTarget.ROUTINE
    }
