package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.core.routine.RoutineVariant
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TimePickDialog
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.planner.Availability
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.Reason
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.toTime
import it.matteopinna.myroutines.feature.calendar.presentation.TimeGrid
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.timeText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.availability_buffer
import it.matteopinna.myroutines.feature.calendar.resources.availability_capacity
import it.matteopinna.myroutines.feature.calendar.resources.availability_default
import it.matteopinna.myroutines.feature.calendar.resources.availability_from
import it.matteopinna.myroutines.feature.calendar.resources.availability_title
import it.matteopinna.myroutines.feature.calendar.resources.availability_to
import it.matteopinna.myroutines.feature.calendar.resources.cancel
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_applied
import it.matteopinna.myroutines.feature.calendar.resources.planner_apply
import it.matteopinna.myroutines.feature.calendar.resources.planner_availability
import it.matteopinna.myroutines.feature.calendar.resources.planner_empty
import it.matteopinna.myroutines.feature.calendar.resources.planner_essential_left
import it.matteopinna.myroutines.feature.calendar.resources.planner_exclude
import it.matteopinna.myroutines.feature.calendar.resources.planner_excluded_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_in_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_include
import it.matteopinna.myroutines.feature.calendar.resources.planner_left_out
import it.matteopinna.myroutines.feature.calendar.resources.planner_overload
import it.matteopinna.myroutines.feature.calendar.resources.planner_past
import it.matteopinna.myroutines.feature.calendar.resources.planner_profile
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_apply
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_later
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_move
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_no_room
import it.matteopinna.myroutines.feature.calendar.resources.planner_replan_title
import it.matteopinna.myroutines.feature.calendar.resources.planner_score
import it.matteopinna.myroutines.feature.calendar.resources.planner_summary
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_plan
import it.matteopinna.myroutines.feature.calendar.resources.planner_tab_priorities
import it.matteopinna.myroutines.feature.calendar.resources.planner_why
import it.matteopinna.myroutines.feature.calendar.resources.profile_free
import it.matteopinna.myroutines.feature.calendar.resources.profile_low_time
import it.matteopinna.myroutines.feature.calendar.resources.profile_normal
import it.matteopinna.myroutines.feature.calendar.resources.profile_recovery
import it.matteopinna.myroutines.feature.calendar.resources.profile_study
import it.matteopinna.myroutines.feature.calendar.resources.profile_travel
import it.matteopinna.myroutines.feature.calendar.resources.profile_workout
import it.matteopinna.myroutines.feature.calendar.resources.reason_asap
import it.matteopinna.myroutines.feature.calendar.resources.reason_context_elsewhere
import it.matteopinna.myroutines.feature.calendar.resources.reason_context_here
import it.matteopinna.myroutines.feature.calendar.resources.reason_due_soon
import it.matteopinna.myroutines.feature.calendar.resources.reason_due_this_week
import it.matteopinna.myroutines.feature.calendar.resources.reason_due_today
import it.matteopinna.myroutines.feature.calendar.resources.reason_energy_fits
import it.matteopinna.myroutines.feature.calendar.resources.reason_energy_too_high
import it.matteopinna.myroutines.feature.calendar.resources.reason_essential
import it.matteopinna.myroutines.feature.calendar.resources.reason_goal_at_risk
import it.matteopinna.myroutines.feature.calendar.resources.reason_goal_off_track
import it.matteopinna.myroutines.feature.calendar.resources.reason_hard_deadline
import it.matteopinna.myroutines.feature.calendar.resources.reason_in_progress
import it.matteopinna.myroutines.feature.calendar.resources.reason_optional
import it.matteopinna.myroutines.feature.calendar.resources.reason_overdue
import it.matteopinna.myroutines.feature.calendar.resources.reason_planned_earlier
import it.matteopinna.myroutines.feature.calendar.resources.reason_planned_today
import it.matteopinna.myroutines.feature.calendar.resources.reason_preferred_today
import it.matteopinna.myroutines.feature.calendar.resources.reason_priority
import it.matteopinna.myroutines.feature.calendar.resources.save
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

private val TWO_PANES_FROM = 900.dp
private val PRIORITY_PANE_WIDTH = 420.dp

/** Daily Planner (spec §7): the day as a timeline next to the ranked tasks, with the reasons for each choice. */
@Composable
fun PlannerScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRun: (String) -> Unit = {},
    onOpenRoutines: () -> Unit = {},
) {
    val viewModel = koinViewModel<PlannerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var editingAvailability by remember { mutableStateOf(false) }
    var showPriorities by rememberSaveable { mutableStateOf(false) }
    val openItem: (CalendarItem) -> Unit = { item ->
        when (val ref = item.ref) {
            is ItemRef.Task -> onOpenTask(ref.id)
            is ItemRef.Routine -> onOpenRoutines()
            else -> onOpenCalendar()
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        Column(Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal)) {
            PageHeader(title = title)
            val current = state
            if (current != null) {
                val proposeNow by viewModel.shouldProposeMorningPlan.collectAsStateWithLifecycle()
                if (proposeNow) {
                    MorningProposalCard(
                        blocks = current.plan.blocks.size,
                        duration = durationText(current.plan.plannedMinutes),
                        onApply = viewModel::applyMorningProposal,
                        onDismiss = viewModel::dismissMorningProposal,
                    )
                }
                DayBar(current, viewModel::goToday, { viewModel.shiftDay(-1) }, { viewModel.shiftDay(1) })
                ProfileRow(current.profile, viewModel::setProfile, onEditAvailability = { editingAvailability = true })
                SituationRow(current.situation, viewModel::setSituation)
                Summary(
                    current,
                    onApply = viewModel::apply,
                    onApplyReplanning = viewModel::applyReplanning,
                    onDismissReplanning = viewModel::dismissReplanning,
                    onSelectRoutineVariant = viewModel::selectRoutineVariant,
                    onStartRoutine = { routineId, variant ->
                        viewModel.startRoutine(routineId, variant, onOpenRun)
                    },
                    onResumeRun = onOpenRun,
                    onOpenRoutines = onOpenRoutines,
                )
                if (!twoPanes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                        FilterChip(
                            selected = !showPriorities,
                            onClick = { showPriorities = false },
                            label = { Text(stringResource(Res.string.planner_tab_plan)) },
                        )
                        FilterChip(
                            selected = showPriorities,
                            onClick = { showPriorities = true },
                            label = { Text(stringResource(Res.string.planner_tab_priorities)) },
                        )
                    }
                }
                val timeline: @Composable (Modifier) -> Unit = { paneModifier ->
                    TimeGrid(
                        days = listOf(current.day),
                        items = current.timeline,
                        today = current.today,
                        now = current.now,
                        onItemClick = openItem,
                        onSlotClick = {},
                        onDayClick = {},
                        modifier = paneModifier,
                        onItemMove = viewModel::moveItem,
                    )
                }
                val priorities: @Composable (Modifier) -> Unit = { paneModifier ->
                    PriorityList(current, onOpenTask, viewModel::toggleExcluded, paneModifier)
                }
                if (twoPanes) {
                    Row(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
                        timeline(Modifier.weight(1f).fillMaxHeight())
                        priorities(
                            Modifier
                                .width(
                                    PRIORITY_PANE_WIDTH,
                                ).fillMaxHeight()
                                .padding(start = AppTheme.spacing.cardGap),
                        )
                    }
                } else if (showPriorities) {
                    priorities(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
                } else {
                    timeline(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp))
                }
                if (editingAvailability) {
                    AvailabilityDialog(
                        profile = current.profile,
                        initial = current.availability,
                        onDismiss = { editingAvailability = false },
                        onSave = {
                            editingAvailability = false
                            viewModel.saveAvailability(current.profile, it)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayBar(state: PlannerUiState, onToday: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onToday) { Text(stringResource(Res.string.go_today)) }
        IconButton(onClick = onPrev) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        Text(
            state.day.longLabel(state.today),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileRow(profile: DayProfile, onSelected: (DayProfile) -> Unit, onEditAvailability: () -> Unit) {
    Text(
        stringResource(Res.string.planner_profile),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        DayProfile.entries.forEach { option ->
            FilterChip(
                selected = option == profile,
                onClick = { onSelected(option) },
                label = { Text(stringResource(option.label())) },
            )
        }
        TextButton(onClick = onEditAvailability) { Text(stringResource(Res.string.planner_availability)) }
    }
}

@Composable
private fun Summary(
    state: PlannerUiState,
    onApply: () -> Unit,
    onApplyReplanning: () -> Unit,
    onDismissReplanning: () -> Unit,
    onSelectRoutineVariant: (String, RoutineVariant) -> Unit,
    onStartRoutine: (String, RoutineVariant) -> Unit,
    onResumeRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
) {
    val plan = state.plan
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        if (!state.canPlan) {
            Text(stringResource(Res.string.planner_past), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                stringResource(
                    Res.string.planner_summary,
                    durationText(plan.freeMinutes),
                    durationText(plan.capacityMinutes),
                    durationText(plan.plannedMinutes),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (plan.deficitMinutes > 0) {
                Warning(
                    stringResource(Res.string.planner_overload, durationText(plan.deficitMinutes)),
                    AppTheme.semanticColors.warning,
                )
            }
            if (plan.essentialLeft.isNotEmpty()) {
                Warning(
                    stringResource(
                        Res.string.planner_essential_left,
                        plan.essentialLeft.joinToString(", ") { it.candidate.title },
                    ),
                    AppTheme.semanticColors.negative,
                )
            }
            if (state.replanning.isNotEmpty()) {
                Replanning(state, onApplyReplanning, onDismissReplanning)
            }
            RoutinePlannerPanel(
                routines = state.routines,
                isToday = state.day == state.today,
                onSelectVariant = onSelectRoutineVariant,
                onStartRoutine = onStartRoutine,
                onResumeRun = onResumeRun,
                onOpenRoutines = onOpenRoutines,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onApply, enabled = !state.saved) {
                    Text(stringResource(if (state.saved) Res.string.planner_applied else Res.string.planner_apply))
                }
            }
        }
    }
}

/** Late tasks that do not fit the day, and the next day with room for each: applied only on request. */
@Composable
private fun Replanning(state: PlannerUiState, onApply: () -> Unit, onDismiss: () -> Unit) {
    val moves = state.replanning
    val placed = moves.filter { it.day != null }
    val parts = mutableListOf<String>()
    for (move in moves) {
        val day = move.day
        parts +=
            if (day == null) {
                stringResource(Res.string.planner_replan_no_room, move.candidate.title)
            } else {
                stringResource(Res.string.planner_replan_move, move.candidate.title, shortDateLabel(day, state.today))
            }
    }
    val proposal = parts.joinToString("; ")
    Warning(stringResource(Res.string.planner_replan_title, moves.size, proposal), AppTheme.semanticColors.warning)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (placed.isNotEmpty()) {
            OutlinedButton(
                onClick = onApply,
            ) { Text(stringResource(Res.string.planner_replan_apply)) }
        }
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.planner_replan_later)) }
    }
}

@Composable
internal fun Warning(text: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(Icons.Rounded.Warning, contentDescription = null, tint = color)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PriorityList(
    state: PlannerUiState,
    onOpenTask: (String) -> Unit,
    onToggleExcluded: (String) -> Unit,
    modifier: Modifier,
) {
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 96.dp)) {
        if (state.ranked.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.planner_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        }
        items(state.ranked, key = { it.first.candidate.id }) { (scored, block) ->
            PriorityRow(
                scored = scored,
                block = block,
                // A goal block has no task behind it: nothing to open.
                onOpen = { if (!scored.candidate.forGoal) onOpenTask(scored.candidate.id) },
                onExclude = { onToggleExcluded(scored.candidate.id) },
            )
        }
        if (state.excluded.isNotEmpty()) {
            item(key = "excluded-header") { SectionHeader(stringResource(Res.string.planner_excluded_title)) }
            items(state.excluded, key = { "excluded-${it.id}" }) { candidate ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        candidate.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { onToggleExcluded(candidate.id) },
                    ) { Text(stringResource(Res.string.planner_include)) }
                }
            }
        }
    }
}

@Composable
private fun PriorityRow(scored: Scored, block: ProposedBlock?, onOpen: () -> Unit, onExclude: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onOpen)
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    scored.candidate.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (block != null) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(
                        if (block != null) {
                            stringResource(Res.string.planner_in_plan, timeText(block.startMinute.toTime()))
                        } else {
                            stringResource(Res.string.planner_left_out)
                        },
                        stringResource(Res.string.planner_score, scored.score),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (block !=
                            null
                        ) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            TextButton(onClick = { expanded = !expanded }) { Text(stringResource(Res.string.planner_why)) }
            TextButton(onClick = onExclude) { Text(stringResource(Res.string.planner_exclude)) }
        }
        if (expanded) {
            scored.factors.forEach { factor ->
                val sign = if (factor.points > 0) "+" else ""
                val label = stringResource(factor.reason.label())
                Text(
                    "${factor.detail?.let { "$label ($it)" } ?: label}: $sign${factor.points}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun AvailabilityDialog(
    profile: DayProfile,
    initial: Availability,
    onDismiss: () -> Unit,
    onSave: (Availability) -> Unit,
) {
    var start by remember { mutableStateOf(initial.start) }
    var end by remember { mutableStateOf(initial.end) }
    var capacity by remember { mutableFloatStateOf(initial.capacityPercent.toFloat()) }
    var buffer by remember { mutableFloatStateOf(initial.bufferMinutes.toFloat()) }
    var defaultMinutes by remember { mutableFloatStateOf(initial.defaultTaskMinutes.toFloat()) }
    var picking by remember { mutableStateOf<Boolean?>(null) }
    val draft = Availability(start, end, capacity.roundToInt(), buffer.roundToInt(), defaultMinutes.roundToInt())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.availability_title, stringResource(profile.label()))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.availability_from), modifier = Modifier.weight(1f))
                    TextButton(onClick = { picking = true }) { Text(timeText(start)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.availability_to), modifier = Modifier.weight(1f))
                    TextButton(onClick = { picking = false }) { Text(timeText(end)) }
                }
                Text(stringResource(Res.string.availability_capacity, draft.capacityPercent))
                Slider(value = capacity, onValueChange = { capacity = it }, valueRange = 10f..100f, steps = 17)
                Text(stringResource(Res.string.availability_buffer, draft.bufferMinutes))
                Slider(value = buffer, onValueChange = { buffer = it }, valueRange = 0f..30f, steps = 5)
                Text(stringResource(Res.string.availability_default, draft.defaultTaskMinutes))
                Slider(
                    value = defaultMinutes,
                    onValueChange = { defaultMinutes = it },
                    valueRange = 15f..120f,
                    steps = 6,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }, enabled = draft.isValid()) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )

    picking?.let { isStart ->
        val label = stringResource(if (isStart) Res.string.availability_from else Res.string.availability_to)
        TimePickDialog(label, if (isStart) start else end, onDismiss = { picking = null }) { time: LocalTime ->
            if (isStart) start = time else end = time
            picking = null
        }
    }
}

/** "4 h 25 min", "45 min", "2 h". */
internal fun durationText(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}

internal fun DayProfile.label(): StringResource =
    when (this) {
        DayProfile.NORMAL -> Res.string.profile_normal
        DayProfile.STUDY -> Res.string.profile_study
        DayProfile.WORKOUT -> Res.string.profile_workout
        DayProfile.FREE -> Res.string.profile_free
        DayProfile.RECOVERY -> Res.string.profile_recovery
        DayProfile.LOW_TIME -> Res.string.profile_low_time
        DayProfile.TRAVEL -> Res.string.profile_travel
    }

internal fun Reason.label(): StringResource =
    when (this) {
        Reason.OVERDUE -> Res.string.reason_overdue
        Reason.DUE_TODAY -> Res.string.reason_due_today
        Reason.HARD_DEADLINE -> Res.string.reason_hard_deadline
        Reason.DUE_SOON -> Res.string.reason_due_soon
        Reason.DUE_THIS_WEEK -> Res.string.reason_due_this_week
        Reason.PLANNED_TODAY -> Res.string.reason_planned_today
        Reason.PLANNED_EARLIER -> Res.string.reason_planned_earlier
        Reason.PREFERRED_TODAY -> Res.string.reason_preferred_today
        Reason.ASAP -> Res.string.reason_asap
        Reason.PRIORITY -> Res.string.reason_priority
        Reason.IN_PROGRESS -> Res.string.reason_in_progress
        Reason.ESSENTIAL -> Res.string.reason_essential
        Reason.OPTIONAL -> Res.string.reason_optional
        Reason.GOAL_OFF_TRACK -> Res.string.reason_goal_off_track
        Reason.GOAL_AT_RISK -> Res.string.reason_goal_at_risk
        Reason.CONTEXT_HERE -> Res.string.reason_context_here
        Reason.CONTEXT_ELSEWHERE -> Res.string.reason_context_elsewhere
        Reason.ENERGY_FITS -> Res.string.reason_energy_fits
        Reason.ENERGY_TOO_HIGH -> Res.string.reason_energy_too_high
    }
