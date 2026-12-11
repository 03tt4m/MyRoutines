package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.presentation.quick.QuickCards
import it.matteopinna.myroutines.feature.calendar.presentation.quick.QuickTarget

/** What the parts of the screen ask the screen to do. */
internal class PlannerActions(
    val openTask: (String) -> Unit,
    val openItem: (CalendarItem) -> Unit,
    val tapSlot: (minute: Int) -> Unit,
    val chooseTime: (taskId: String) -> Unit,
    val openDaySettings: () -> Unit,
)

/**
 * Touching a task or an event opens the quick card, as on the Calendar; "Altre opzioni" there leads to the
 * full page.
 */
internal fun plannerActions(
    quick: QuickCards,
    openPage: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenRoutines: () -> Unit,
    tapSlot: (Int) -> Unit,
    chooseTime: (String) -> Unit,
    openDaySettings: () -> Unit,
): PlannerActions {
    val openTask = { id: String -> quick.open(QuickTarget.Task(id)) { openPage(id) } }
    return PlannerActions(
        openTask = openTask,
        openItem = { touched ->
            quick.withTask(touched) { item ->
                when (val ref = item.ref) {
                    is ItemRef.Task -> openTask(ref.id)
                    is ItemRef.Event -> quick.open(QuickTarget.Event(ref.id, ref.occurrence), onOpenCalendar)
                    is ItemRef.Google -> quick.open(QuickTarget.Google(ref.id), onOpenCalendar)
                    is ItemRef.Routine -> onOpenRoutines()
                    else -> onOpenCalendar()
                }
            }
        },
        tapSlot = tapSlot,
        chooseTime = chooseTime,
        openDaySettings = openDaySettings,
    )
}

internal fun besidePane(
    quick: QuickCards,
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    actions: PlannerActions,
    openTask: String?,
    taskPage: TaskPageSlot,
    onCloseTask: () -> Unit,
): (@Composable (Modifier) -> Unit)? =
    when {
        quick.isOpen -> {
            { side ->
                Column(side) {
                    quick.taskId?.let { TaskTimeButtons(it, viewModel, actions) }
                    quick.Panel(current.today, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }

        openTask != null -> {
            { side ->
                Column(side) {
                    TaskTimeButtons(openTask, viewModel, actions)
                    taskPage(openTask, onCloseTask, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }

        else -> {
            null
        }
    }

internal fun List<CalendarItem>.sortedByStart() = sortedWith(compareBy({ !it.allDay }, { it.start }))

internal fun PlannerActions.openingTrips(travel: TravelProposals, onTrip: (TravelLeg) -> Unit): PlannerActions {
    val open = openItem
    return PlannerActions(
        openTask,
        { item -> travel.legOf(item)?.let(onTrip) ?: open(item) },
        tapSlot,
        chooseTime,
        openDaySettings,
    )
}
