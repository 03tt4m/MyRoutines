package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LocalLateTasks
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.presentation.SeriesQuestion
import it.matteopinna.myroutines.feature.calendar.presentation.quick.QuickCards
import it.matteopinna.myroutines.feature.calendar.presentation.quick.QuickTarget
import it.matteopinna.myroutines.feature.calendar.presentation.quick.rememberQuickCards
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANES_FROM = 900.dp

/** The page of a task, given by the app: the Planner shows it without leaving the day. */
typealias TaskPageSlot = @Composable (taskId: String, onClose: () -> Unit, modifier: Modifier) -> Unit

/** Daily Planner (spec §7): the day as a timeline, with the ranked tasks beside it or behind a tab. */
@Composable
fun PlannerScreen(
    title: String,
    taskPage: TaskPageSlot,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRun: (String) -> Unit = {},
    onOpenRoutines: () -> Unit = {},
) {
    val viewModel = koinViewModel<PlannerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    SeriesQuestion(viewModel.series)
    var daySettings by remember { mutableStateOf(false) }
    var editingHours by remember { mutableStateOf(false) }
    var openTask by rememberSaveable { mutableStateOf<String?>(null) }
    var slot by remember { mutableStateOf<Int?>(null) }
    var timing by remember { mutableStateOf<String?>(null) }
    val quick = rememberQuickCards(onOpenTask = { openTask = it }, onNewEvent = { _, _ -> onOpenCalendar() })
    val actions =
        plannerActions(
            quick = quick,
            openPage = { openTask = it },
            onOpenCalendar = onOpenCalendar,
            onOpenRoutines = onOpenRoutines,
            tapSlot = { slot = it },
            chooseTime = { timing = it },
            openDaySettings = { daySettings = true },
        )

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= TWO_PANES_FROM
        Column(Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal)) {
            // On a phone the title would take the room of the day.
            if (wide) PageHeader(title = title)
            val current = state ?: return@Column
            val proposeNow by viewModel.shouldProposeMorningPlan.collectAsStateWithLifecycle()
            PlannerBar(current, viewModel, actions, proposeNow) { editingHours = true }
            HoursQuestion(current, viewModel.settings::setHours)
            PlanAlerts(current, viewModel.schedule::applyReplanning, viewModel::dismissReplanning)
            MoveSuggestions(current.moves, viewModel.schedule::move)
            val travel = rememberTravelProposals(current)
            var trip by remember { mutableStateOf<TravelLeg?>(null) }
            // The trips not approved yet are on the day at once; touching one asks to approve it.
            val withTrips = current.copy(timeline = (current.timeline + travel.items(current.day)).sortedByStart())
            val dayActions = actions.openingTrips(travel) { trip = it }
            trip?.let { ApproveTripDialog(current, travel, it) { trip = null } }
            // The viewed day has its own list of what ends too late.
            CompositionLocalProvider(LocalLateTasks provides current.late.map { it.id }.toSet()) {
                val beside =
                    besidePane(quick, current, viewModel, dayActions, openTask, taskPage) { openTask = null }
                PlannerPanes(withTrips, viewModel, dayActions, wide, beside.takeIf { wide })
            }
            quick.Follow(current.timeline)
        }
        val current = state ?: return@BoxWithConstraints
        if (editingHours) {
            HoursDialog(current, viewModel.settings::setHours, viewModel.settings::setRest) {
                editingHours =
                    false
            }
        }
        val shown = openTask
        if (!wide) quick.Dialog(current.today)
        if (!wide && shown != null) TaskOverlay(shown, taskPage, viewModel, actions) { openTask = null }
        if (daySettings) {
            val travel = rememberTravelProposals(current)
            DaySettingsSheet(current, viewModel, onOpenRun, onOpenRoutines, travel) { daySettings = false }
        }
        PlacementDialogs(current, viewModel, slot, timing) {
            slot = null
            timing = null
        }
    }
}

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
private fun plannerActions(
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
        openItem = { item ->
            when (val ref = item.ref) {
                is ItemRef.Task -> openTask(ref.id)
                is ItemRef.Event -> quick.open(QuickTarget.Event(ref.id, ref.occurrence), onOpenCalendar)
                is ItemRef.Google -> quick.open(QuickTarget.Google(ref.id), onOpenCalendar)
                is ItemRef.Routine -> onOpenRoutines()
                else -> onOpenCalendar()
            }
        },
        tapSlot = tapSlot,
        chooseTime = chooseTime,
        openDaySettings = openDaySettings,
    )
}

private fun besidePane(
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

private fun List<CalendarItem>.sortedByStart() = sortedWith(compareBy({ !it.allDay }, { it.start }))

private fun PlannerActions.openingTrips(travel: TravelProposals, onTrip: (TravelLeg) -> Unit): PlannerActions {
    val open = openItem
    return PlannerActions(
        openTask,
        { item -> travel.legOf(item)?.let(onTrip) ?: open(item) },
        tapSlot,
        chooseTime,
        openDaySettings,
    )
}
