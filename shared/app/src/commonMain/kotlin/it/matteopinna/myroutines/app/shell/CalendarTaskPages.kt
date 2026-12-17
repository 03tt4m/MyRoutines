package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarTaskSlots
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskDeletion
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskEditor
import it.matteopinna.myroutines.feature.tasks.presentation.editor.TaskMessages

/** The task page inside the Calendar: saving or cancelling its form goes straight back to the calendar. */
internal fun calendarTaskSlots(shell: ShellState) =
    CalendarTaskSlots(
        page = { taskId, onClose, pageModifier ->
            var shown by remember(taskId) { mutableStateOf(taskId) }
            var wasEditing by remember(taskId) { mutableStateOf(false) }
            TaskEditor(
                taskId = shown,
                onClose = onClose,
                onOpenSubtask = { shown = it },
                modifier = pageModifier,
                onStartTimer = shell::startTimer,
                onEditingChange = { editing ->
                    if (editing) {
                        wasEditing = true
                    } else if (wasEditing) {
                        onClose()
                    }
                },
            )
        },
        deletion = { taskId, onDismiss, onDeleted -> TaskDeletion(taskId, onDismiss, onDeleted) },
        messages = { TaskMessages(it) },
    )
