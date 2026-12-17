package it.matteopinna.myroutines.app.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.navigation.Destination
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.inbox.InboxDraft
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.InboxDraftSaver
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import kotlinx.datetime.LocalDate

/** What the shell has open and what it is still handing over to a section. */
internal class ShellState(
    val navigate: (Destination) -> Unit,
    capturing: MutableState<Boolean>,
    searching: MutableState<Boolean>,
    showingShortcuts: MutableState<Boolean>,
    pendingTaskId: MutableState<String?>,
    pendingTimerTaskId: MutableState<String?>,
    pendingRunId: MutableState<String?>,
    pendingProjectFilter: MutableState<String?>,
    pendingChecklistId: MutableState<String?>,
    pendingDraft: MutableState<InboxDraft?>,
    focusRequested: MutableState<Boolean>,
    focusing: MutableState<Boolean>,
    pendingEvent: MutableState<ItemRef?>,
    pendingPlannerDay: MutableState<LocalDate?>,
    pendingCalendarDay: MutableState<LocalDate?>,
) {
    var capturing by capturing
    var searching by searching
    var showingShortcuts by showingShortcuts
    var pendingTaskId by pendingTaskId

    /** Whether [pendingTaskId] is to be opened in its form. */
    var pendingTaskInForm by mutableStateOf(false)
        private set
    var pendingTimerTaskId by pendingTimerTaskId
    var pendingRunId by pendingRunId
    var pendingProjectFilter by pendingProjectFilter
    var pendingChecklistId by pendingChecklistId
    var pendingDraft by pendingDraft
    var focusRequested by focusRequested
    var pendingEvent by pendingEvent
    var pendingPlannerDay by pendingPlannerDay
    var pendingCalendarDay by pendingCalendarDay

    /** Focus hides navigation so only the running session is on screen (spec §6 Focus mode). */
    var focusing by focusing

    fun openEvent(ref: ItemRef) {
        pendingEvent = ref
        navigate(Destination.CALENDAR)
    }

    fun openPlanner(day: LocalDate) {
        pendingPlannerDay = day
        navigate(Destination.PLANNER)
    }

    /** A past day from Today, shown in the Calendar's day view where events, tasks and routines sit at their time. */
    fun openCalendarDay(day: LocalDate) {
        pendingCalendarDay = day
        navigate(Destination.CALENDAR)
    }

    fun openTask(id: String) {
        pendingTaskInForm = false
        pendingTaskId = id
        navigate(Destination.TASKS)
    }

    /** A task just made from an Inbox entry, opened ready to be completed with the rest. */
    fun editTask(id: String) {
        openTask(id)
        pendingTaskInForm = true
    }

    fun startTimer(id: String) {
        pendingTimerTaskId = id
        navigate(Destination.TIMER)
    }

    fun openRun(id: String) {
        pendingRunId = id
        navigate(Destination.ROUTINES)
    }

    fun openProjectTasks(id: String) {
        pendingProjectFilter = id
        navigate(Destination.TASKS)
    }

    fun openChecklist(id: String) {
        pendingChecklistId = id
        navigate(Destination.CHECKLIST)
    }

    fun convert(draft: InboxDraft) {
        pendingDraft = draft
        when (draft.type) {
            ConversionType.PROJECT -> navigate(Destination.PROJECTS)
            ConversionType.EVENT -> navigate(Destination.CALENDAR)
            ConversionType.ROUTINE -> navigate(Destination.ROUTINES)
            ConversionType.GOAL -> navigate(Destination.GOALS)
        }
    }

    fun conversion(onSaved: (InboxDraft, String) -> Unit): InboxConversion =
        InboxConversion(pending = pendingDraft, onTaken = { pendingDraft = null }, onSaved = onSaved)
}

@Composable
internal fun rememberShellState(navigate: (Destination) -> Unit): ShellState {
    val capturing = rememberSaveable { mutableStateOf(false) }
    val searching = rememberSaveable { mutableStateOf(false) }
    val showingShortcuts = rememberSaveable { mutableStateOf(false) }
    val pendingTaskId = rememberSaveable { mutableStateOf<String?>(null) }
    val pendingTimerTaskId = rememberSaveable { mutableStateOf<String?>(null) }
    val pendingRunId = rememberSaveable { mutableStateOf<String?>(null) }
    val pendingProjectFilter = rememberSaveable { mutableStateOf<String?>(null) }
    val pendingChecklistId = rememberSaveable { mutableStateOf<String?>(null) }
    val pendingDraft = rememberSaveable(stateSaver = InboxDraftSaver) { mutableStateOf<InboxDraft?>(null) }
    val focusRequested = remember { mutableStateOf(false) }
    val focusing = remember { mutableStateOf(false) }
    val pendingEvent = remember { mutableStateOf<ItemRef?>(null) }
    val pendingPlannerDay = remember { mutableStateOf<LocalDate?>(null) }
    val pendingCalendarDay = remember { mutableStateOf<LocalDate?>(null) }
    return remember {
        ShellState(
            navigate,
            capturing,
            searching,
            showingShortcuts,
            pendingTaskId,
            pendingTimerTaskId,
            pendingRunId,
            pendingProjectFilter,
            pendingChecklistId,
            pendingDraft,
            focusRequested,
            focusing,
            pendingEvent,
            pendingPlannerDay,
            pendingCalendarDay,
        )
    }
}
