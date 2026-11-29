package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarView
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.periodLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.Warning
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.presentation.planner.label
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_score
import it.matteopinna.myroutines.feature.calendar.resources.week_apply
import it.matteopinna.myroutines.feature.calendar.resources.week_choose_day
import it.matteopinna.myroutines.feature.calendar.resources.week_close
import it.matteopinna.myroutines.feature.calendar.resources.week_closed
import it.matteopinna.myroutines.feature.calendar.resources.week_day_empty
import it.matteopinna.myroutines.feature.calendar.resources.week_discard
import it.matteopinna.myroutines.feature.calendar.resources.week_left
import it.matteopinna.myroutines.feature.calendar.resources.week_load
import it.matteopinna.myroutines.feature.calendar.resources.week_move
import it.matteopinna.myroutines.feature.calendar.resources.week_next
import it.matteopinna.myroutines.feature.calendar.resources.week_note
import it.matteopinna.myroutines.feature.calendar.resources.week_overload
import it.matteopinna.myroutines.feature.calendar.resources.week_past
import it.matteopinna.myroutines.feature.calendar.resources.week_previous
import it.matteopinna.myroutines.feature.calendar.resources.week_proposal
import it.matteopinna.myroutines.feature.calendar.resources.week_propose
import it.matteopinna.myroutines.feature.calendar.resources.week_proposed
import it.matteopinna.myroutines.feature.calendar.resources.week_remove
import it.matteopinna.myroutines.feature.calendar.resources.week_tab_days
import it.matteopinna.myroutines.feature.calendar.resources.week_tab_unplanned
import it.matteopinna.myroutines.feature.calendar.resources.week_this
import it.matteopinna.myroutines.feature.calendar.resources.week_unplanned
import it.matteopinna.myroutines.feature.calendar.resources.week_unplanned_empty
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TWO_PANES_FROM = 900.dp
private val SIDE_PANE_WIDTH = 400.dp

/** Weekly planning (spec §7): each day's load against its free time, and the tasks still without a day. */
@Composable
fun WeekPlanScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<WeekPlanViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    var showUnplanned by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        Column(Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.pageHorizontal)) {
            PageHeader(title = title)
            val current = state
            if (current != null) {
                WeekBar(current, viewModel)
                ProposalBar(current, viewModel)
                if (!twoPanes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                        FilterChip(
                            selected = !showUnplanned,
                            onClick = { showUnplanned = false },
                            label = { Text(stringResource(Res.string.week_tab_days)) },
                        )
                        FilterChip(
                            selected = showUnplanned,
                            onClick = { showUnplanned = true },
                            label = {
                                Text(
                                    "${stringResource(Res.string.week_tab_unplanned)} (${current.unplanned.size})",
                                )
                            },
                        )
                    }
                }
                val contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                if (twoPanes) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        LazyColumn(Modifier.weight(1f).fillMaxHeight(), contentPadding = contentPadding) {
                            days(current, viewModel, onOpenTask)
                        }
                        LazyColumn(
                            Modifier.width(SIDE_PANE_WIDTH).fillMaxHeight().padding(start = AppTheme.spacing.cardGap),
                            contentPadding = contentPadding,
                        ) {
                            unplanned(current, viewModel, onOpenTask)
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = contentPadding) {
                        if (showUnplanned) {
                            unplanned(
                                current,
                                viewModel,
                                onOpenTask,
                            )
                        } else {
                            days(current, viewModel, onOpenTask)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekBar(state: WeekPlanUiState, viewModel: WeekPlanViewModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = viewModel::goThisWeek) { Text(stringResource(Res.string.week_this)) }
        IconButton(onClick = { viewModel.shiftWeek(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.week_previous),
            )
        }
        IconButton(onClick = { viewModel.shiftWeek(1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.week_next),
            )
        }
        Text(
            periodLabel(CalendarView.WEEK, state.weekStart, state.weekEnd, state.weekStart),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
}

@Composable
private fun ProposalBar(state: WeekPlanUiState, viewModel: WeekPlanViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        when {
            !state.canPlan -> {
                Text(stringResource(Res.string.week_past), style = MaterialTheme.typography.bodyMedium)
            }

            state.hasProposal -> {
                val count = state.days.sumOf { day -> day.tasks.count { it.proposed } }
                Text(stringResource(Res.string.week_proposal, count), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    Button(onClick = viewModel::applyProposal) { Text(stringResource(Res.string.week_apply)) }
                    OutlinedButton(
                        onClick = viewModel::discardProposal,
                    ) { Text(stringResource(Res.string.week_discard)) }
                }
            }

            else -> {
                Button(onClick = viewModel::propose, enabled = state.unplanned.isNotEmpty()) {
                    Text(stringResource(Res.string.week_propose))
                }
            }
        }
    }
}

private fun LazyListScope.days(state: WeekPlanUiState, viewModel: WeekPlanViewModel, onOpenTask: (String) -> Unit) {
    items(state.days, key = { it.day.toString() }) { day ->
        DayCard(state, day, viewModel, onOpenTask)
    }
    item(key = "week-note-${state.weekStart}") { WeekNote(state.saved, viewModel::close) }
}

@Composable
private fun DayCard(state: WeekPlanUiState, day: WeekDay, viewModel: WeekPlanViewModel, onOpenTask: (String) -> Unit) {
    val past = day.day < state.today
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = AppTheme.spacing.cardGap)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                day.day.longLabel(state.today),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (day.day == state.today) FontWeight.Bold else FontWeight.Medium,
                color = if (past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            ProfileMenu(day.profile, enabled = !past) { viewModel.setProfile(day.day, it) }
        }
        if (!past) {
            val load = day.load
            LinearProgressIndicator(
                progress = {
                    if (load.capacityMinutes >
                        0
                    ) {
                        (load.plannedMinutes.toFloat() / load.capacityMinutes).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                },
                color = if (load.overloaded) AppTheme.semanticColors.warning else MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(
                    Res.string.week_load,
                    durationText(day.commitmentMinutes),
                    durationText(load.plannedMinutes),
                    durationText(load.capacityMinutes),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (load.overloaded) {
                Warning(
                    stringResource(Res.string.week_overload, durationText(load.plannedMinutes - load.capacityMinutes)),
                    AppTheme.semanticColors.warning,
                )
            }
        }
        if (day.tasks.isEmpty()) {
            Text(
                stringResource(Res.string.week_day_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        day.tasks.forEach { task ->
            TaskLine(
                scored = task.scored,
                detail =
                    listOfNotNull(
                        durationText(task.minutes),
                        if (task.proposed) stringResource(Res.string.week_proposed) else null,
                    ).joinToString(" · "),
                highlight = task.proposed,
                days = state.days.map { it.day }.filter { it >= state.today },
                today = state.today,
                moveLabel = stringResource(Res.string.week_move),
                onOpen = { onOpenTask(task.scored.candidate.id) },
                onMove = { viewModel.moveTask(task.scored, it) },
                canRemove = true,
            )
        }
    }
}

private fun LazyListScope.unplanned(
    state: WeekPlanUiState,
    viewModel: WeekPlanViewModel,
    onOpenTask: (String) -> Unit,
) {
    item(key = "unplanned-header") {
        SectionHeader(stringResource(if (state.hasProposal) Res.string.week_left else Res.string.week_unplanned))
    }
    if (state.unplanned.isEmpty()) {
        item(key = "unplanned-empty") {
            Text(
                stringResource(Res.string.week_unplanned_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    items(state.unplanned, key = { "unplanned-${it.candidate.id}" }) { scored ->
        TaskLine(
            scored = scored,
            detail =
                listOfNotNull(
                    durationText(scored.candidate.estimateMinutes ?: state.defaultMinutes),
                    scored.candidate.dueDate?.longLabel(state.today),
                    stringResource(Res.string.planner_score, scored.score),
                ).joinToString(" · "),
            highlight = false,
            days = state.days.map { it.day }.filter { it >= state.today },
            today = state.today,
            moveLabel = stringResource(Res.string.week_choose_day),
            onOpen = { onOpenTask(scored.candidate.id) },
            onMove = { viewModel.moveTask(scored, it) },
            canRemove = false,
        )
    }
}

@Composable
private fun TaskLine(
    scored: Scored,
    detail: String,
    highlight: Boolean,
    days: List<LocalDate>,
    today: LocalDate,
    moveLabel: String,
    onOpen: () -> Unit,
    onMove: (LocalDate?) -> Unit,
    canRemove: Boolean,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                scored.candidate.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (days.isNotEmpty() || canRemove) {
            Box {
                TextButton(onClick = { menu = true }) { Text(moveLabel) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    days.forEach { day ->
                        DropdownMenuItem(
                            text = { Text(day.longLabel(today)) },
                            onClick = {
                                menu = false
                                onMove(day)
                            },
                        )
                    }
                    if (canRemove) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.week_remove)) },
                            onClick = {
                                menu = false
                                onMove(null)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMenu(profile: DayProfile, enabled: Boolean, onSelected: (DayProfile) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, enabled = enabled) {
            Text(stringResource(profile.label()))
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DayProfile.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label())) },
                    onClick = {
                        open = false
                        onSelected(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun WeekNote(saved: PlanReview?, onClose: (String) -> Unit) {
    var note by rememberSaveable(saved) { mutableStateOf(saved?.note.orEmpty()) }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (saved != null) {
            Text(
                stringResource(Res.string.week_closed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(Res.string.week_note)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onClose(note) }) { Text(stringResource(Res.string.week_close)) }
    }
}
