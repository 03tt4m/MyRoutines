package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import it.matteopinna.myroutines.feature.calendar.presentation.planner.TaskPageSlot

/** Asks to confirm deleting [taskId] (nothing while null) and deletes it. */
typealias TaskDeletionSlot = @Composable (taskId: String?, onDismiss: () -> Unit, onDeleted: () -> Unit) -> Unit

/** What the Calendar borrows from the tasks feature, to handle a task without leaving the page. */
class CalendarTaskSlots(
    val page: TaskPageSlot,
    val deletion: TaskDeletionSlot,
    /** What the task has to say (with "Annulla"), kept after its page is closed. */
    val messages: @Composable (taskId: String?) -> Unit,
)

/** The task whose page is open over the calendar, and the one waiting to be deleted. */
internal class CalendarTaskState(
    opened: MutableState<String?>,
    deleting: MutableState<String?>,
) {
    var opened by opened
    var deleting by deleting
    val open: (String) -> Unit = { this.opened = it }
    val delete: (String) -> Unit = { this.deleting = it }
}

@Composable
internal fun rememberCalendarTaskState(): CalendarTaskState {
    val opened = rememberSaveable { mutableStateOf<String?>(null) }
    val deleting = remember { mutableStateOf<String?>(null) }
    return remember { CalendarTaskState(opened, deleting) }
}

/** Drawn last, over the calendar: the task's page and the question before deleting. */
@Composable
internal fun CalendarTaskLayer(state: CalendarTaskState, slots: CalendarTaskSlots, onDeleted: () -> Unit) {
    slots.messages(state.opened)
    state.opened?.let { CalendarTaskPage(it, slots.page) { state.opened = null } }
    slots.deletion(state.deleting, { state.deleting = null }) {
        onDeleted()
        state.deleting = null
    }
}

/** The task's page over the calendar, which stays as it was underneath. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CalendarTaskPage(taskId: String, page: TaskPageSlot, onClose: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Declared first: the form's own back handling comes after and wins while it is open.
        BackHandler(onBack = onClose)
        page(taskId, onClose, Modifier.fillMaxSize())
    }
}
