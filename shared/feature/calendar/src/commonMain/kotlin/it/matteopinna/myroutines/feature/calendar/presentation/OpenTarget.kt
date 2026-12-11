package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.ItemRef

/** The editor target of an event, the app's or Google's; null for what does not open in the Calendar. */
internal fun ItemRef.editorTarget(): String? =
    when (this) {
        is ItemRef.Event -> EditorTarget(id, occurrence.toString(), "").encode()
        is ItemRef.Google -> EditorTarget.google(id).encode()
        else -> null
    }

/** Opens what lives in another page of the app; nothing for what the Calendar edits itself. */
internal fun ItemRef.openOutside(onTask: (String) -> Unit, onRoutines: () -> Unit, onActivity: () -> Unit) {
    when (this) {
        is ItemRef.Task -> onTask(id)
        is ItemRef.TaskForecast -> onTask(taskId)
        is ItemRef.Routine -> onRoutines()
        is ItemRef.Activity -> onActivity()
        else -> Unit
    }
}
