package it.matteopinna.myroutines.notifications.presentation

import androidx.compose.runtime.saveable.listSaver
import it.matteopinna.myroutines.notifications.domain.ReminderRepeat

/** Keeps the chosen repetition across a recreation of the dialog. */
internal val RepeatSaver =
    listSaver<ReminderRepeat?, Int>(
        save = { value -> value?.let { listOf(it.everyMinutes, it.times, if (it.escalate) 1 else 0) }.orEmpty() },
        restore = { if (it.isEmpty()) null else ReminderRepeat(it[0], it[1], it[2] == 1) },
    )
