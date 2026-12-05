package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.feature.calendar.domain.EventKind
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import it.matteopinna.myroutines.feature.calendar.domain.TaskTarget
import it.matteopinna.myroutines.feature.calendar.domain.withAllDay
import it.matteopinna.myroutines.feature.calendar.domain.withStart
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

// The fields the editor changes, each as a transformation of the draft.

fun EventEditorViewModel.setAllDay(allDay: Boolean) = update { it.withAllDay(allDay) }

/** Moving the start keeps the length, as in every calendar. */
fun EventEditorViewModel.setStart(date: LocalDate, time: LocalTime?) = update { it.withStart(date, time) }

fun EventEditorViewModel.setEnd(date: LocalDate, time: LocalTime?) =
    update {
        it.copy(
            endDate = date,
            endTime =
                time ?: it.endTime,
        )
    }

fun EventEditorViewModel.setKind(kind: EventKind) =
    update {
        it.copy(
            kind = kind,
            taskId =
                if (kind ==
                    EventKind.BLOCK
                ) {
                    it.taskId
                } else {
                    null
                },
            goalId = if (kind == EventKind.BLOCK) it.goalId else null,
        )
    }

fun EventEditorViewModel.setPresence(presence: Presence) = update { it.copy(presence = presence) }

/** A block takes the task's title when it has none yet. */
fun EventEditorViewModel.setTask(
    task: TaskTarget?,
) = update { it.copy(taskId = task?.id, title = it.title.ifBlank { task?.title.orEmpty() }) }
