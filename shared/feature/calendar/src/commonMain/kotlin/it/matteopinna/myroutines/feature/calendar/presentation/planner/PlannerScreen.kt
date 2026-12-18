package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import it.matteopinna.myroutines.feature.calendar.domain.planner.TravelLeg
import it.matteopinna.myroutines.feature.calendar.presentation.ProvideTaskChecks
import it.matteopinna.myroutines.feature.calendar.presentation.SeriesQuestion
import it.matteopinna.myroutines.feature.calendar.presentation.quick.rememberQuickCards
import kotlinx.datetime.LocalDate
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
    /** A day asked for from another page. */
    openDay: LocalDate? = null,
    onDayOpened: () -> Unit = {},
) {
    val viewModel = koinViewModel<PlannerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    SeriesQuestion(viewModel.series)
    LaunchedEffect(openDay) {
        viewModel.showDay(openDay ?: return@LaunchedEffect)
        onDayOpened()
    }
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
            // On a phone the tools of the day sit beside the title, to leave the bar to the day itself.
            PageHeader(title = title) { if (!wide && state != null) DayTools(viewModel, actions) }
            val current = state ?: return@Column
            val proposeNow by viewModel.shouldProposeMorningPlan.collectAsStateWithLifecycle()
            PlannerBar(current, viewModel, actions, proposeNow, wide) { editingHours = true }
            val travel = rememberTravelProposals(current)
            var trip by remember { mutableStateOf<TravelLeg?>(null) }
            // The trips not approved yet are on the day at once; touching one asks to approve it.
            val withTrips = current.copy(timeline = (current.timeline + travel.items(current.day)).sortedByStart())
            val dayActions = actions.openingTrips(travel) { trip = it }
            trip?.let { ApproveTripDialog(current, travel, it) { trip = null } }
            PlannerNotices(current, wide) {
                HoursQuestion(current, viewModel.settings::setHours)
                PlanAlerts(
                    withTrips,
                    viewModel.schedule::applyReplanning,
                    viewModel::dismissReplanning,
                    onMove = { item, minutes -> viewModel.moveItem(item, 0, minutes) },
                    onOpen = dayActions.openItem,
                    onApprove = viewModel::approveOverlap,
                )
                MoveSuggestions(current.moves, viewModel.schedule::move)
            }
            // The viewed day has its own list of what ends too late.
            CompositionLocalProvider(LocalLateTasks provides current.late.map { it.id }.toSet()) {
                val beside =
                    besidePane(quick, current, viewModel, dayActions, openTask, taskPage) { openTask = null }
                ProvideTaskChecks({ openTask = it }) {
                    PlannerPanes(withTrips, viewModel, dayActions, wide, beside.takeIf { wide })
                }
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
