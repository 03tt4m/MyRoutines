package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewTask
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.presentation.planner.label
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.planner_profile
import it.matteopinna.myroutines.feature.calendar.resources.review_close
import it.matteopinna.myroutines.feature.calendar.resources.review_day_closed
import it.matteopinna.myroutines.feature.calendar.resources.review_day_skipped
import it.matteopinna.myroutines.feature.calendar.resources.review_done
import it.matteopinna.myroutines.feature.calendar.resources.review_empty
import it.matteopinna.myroutines.feature.calendar.resources.review_estimate_row
import it.matteopinna.myroutines.feature.calendar.resources.review_estimates
import it.matteopinna.myroutines.feature.calendar.resources.review_focus
import it.matteopinna.myroutines.feature.calendar.resources.review_interruptions
import it.matteopinna.myroutines.feature.calendar.resources.review_move_all
import it.matteopinna.myroutines.feature.calendar.resources.review_move_tomorrow
import it.matteopinna.myroutines.feature.calendar.resources.review_not_done
import it.matteopinna.myroutines.feature.calendar.resources.review_note
import it.matteopinna.myroutines.feature.calendar.resources.review_numbers
import it.matteopinna.myroutines.feature.calendar.resources.review_open_planner
import it.matteopinna.myroutines.feature.calendar.resources.review_plan_done
import it.matteopinna.myroutines.feature.calendar.resources.review_rating
import it.matteopinna.myroutines.feature.calendar.resources.review_realism
import it.matteopinna.myroutines.feature.calendar.resources.review_routines
import it.matteopinna.myroutines.feature.calendar.resources.review_section_estimates
import it.matteopinna.myroutines.feature.calendar.resources.review_section_feeling
import it.matteopinna.myroutines.feature.calendar.resources.review_section_missed
import it.matteopinna.myroutines.feature.calendar.resources.review_section_planned
import it.matteopinna.myroutines.feature.calendar.resources.review_section_spontaneous
import it.matteopinna.myroutines.feature.calendar.resources.review_section_tomorrow
import it.matteopinna.myroutines.feature.calendar.resources.review_section_unplanned_done
import it.matteopinna.myroutines.feature.calendar.resources.review_skip
import it.matteopinna.myroutines.feature.calendar.resources.review_tracked
import it.matteopinna.myroutines.feature.calendar.resources.review_unplan
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Daily review (spec §7): optional, filled in from the data, closed by the user. */
@Composable
fun DayReviewScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<DayReviewViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = LayoutWidths.contentMax)
                .fillMaxSize()
                .padding(horizontal = AppTheme.spacing.pageHorizontal),
        ) {
            PageHeader(title = title)
            val current = state
            if (current != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = viewModel::goToday) { Text(stringResource(Res.string.go_today)) }
                    IconButton(onClick = { viewModel.shiftDay(-1) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(Res.string.go_previous),
                        )
                    }
                    IconButton(onClick = { viewModel.shiftDay(1) }, enabled = current.day < current.today) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(Res.string.go_next),
                        )
                    }
                    Text(
                        current.day.longLabel(current.today),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 96.dp)) {
                    reviewContent(current, viewModel, onOpenTask, onOpenPlanner)
                }
            }
        }
    }
}

private fun LazyListScope.reviewContent(
    state: DayReviewUiState,
    viewModel: DayReviewViewModel,
    onOpenTask: (String) -> Unit,
    onOpenPlanner: () -> Unit,
) {
    val summary = state.summary
    state.saved?.let { saved -> item(key = "status") { SavedStatus(saved) } }
    if (summary.isEmpty) {
        item(key = "empty") {
            Text(
                stringResource(Res.string.review_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    } else {
        item(key = "numbers") { Numbers(state) }
    }
    if (summary.missed.isNotEmpty()) {
        item(key = "missed-header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(stringResource(Res.string.review_section_missed), Modifier.weight(1f))
                TextButton(onClick = { viewModel.moveToTomorrow(summary.missed) }) {
                    Text(stringResource(Res.string.review_move_all))
                }
            }
        }
        items(summary.missed, key = { "missed-${it.id}" }) { task ->
            TaskRow(task, onOpen = { onOpenTask(task.id) }) {
                TextButton(onClick = { viewModel.moveToTomorrow(listOf(task)) }) {
                    Text(stringResource(Res.string.review_move_tomorrow))
                }
                if (task.plannedDate != null) {
                    TextButton(onClick = { viewModel.unplan(task) }) { Text(stringResource(Res.string.review_unplan)) }
                }
            }
        }
    }
    if (summary.planned.isNotEmpty()) {
        item(key = "planned-header") { SectionHeader(stringResource(Res.string.review_section_planned)) }
        items(summary.planned, key = { "planned-${it.id}" }) { task -> TaskRow(task, onOpen = { onOpenTask(task.id) }) }
    }
    if (summary.unplannedDone.isNotEmpty()) {
        item(key = "unplanned-header") { SectionHeader(stringResource(Res.string.review_section_unplanned_done)) }
        items(
            summary.unplannedDone,
            key = { "unplanned-${it.id}" },
        ) { task -> TaskRow(task, onOpen = { onOpenTask(task.id) }) }
    }
    if (summary.spontaneous.isNotEmpty()) {
        item(key = "spontaneous-header") { SectionHeader(stringResource(Res.string.review_section_spontaneous)) }
        items(summary.spontaneous.size, key = { "spontaneous-$it" }) { index ->
            val entry = summary.spontaneous[index]
            Line(entry.title, durationText(entry.minutes))
        }
    }
    if (summary.estimates.isNotEmpty()) {
        item(key = "estimates-header") { SectionHeader(stringResource(Res.string.review_section_estimates)) }
        items(summary.estimates.size, key = { "estimate-$it" }) { index ->
            val check = summary.estimates[index]
            Line(
                check.title,
                stringResource(
                    Res.string.review_estimate_row,
                    durationText(check.estimateMinutes),
                    durationText(check.actualMinutes),
                ),
            )
        }
    }
    item(key = "tomorrow") { Tomorrow(state.tomorrowProfile, viewModel::setTomorrowProfile, onOpenPlanner) }
    item(key = "feeling-${state.day}") { Feeling(state.saved, onClose = viewModel::close, onSkip = viewModel::skip) }
}

@Composable
private fun SavedStatus(saved: PlanReview) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(AppTheme.spacing.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(
            if (saved.state == ReviewState.DONE) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Text(
            stringResource(
                if (saved.state ==
                    ReviewState.DONE
                ) {
                    Res.string.review_day_closed
                } else {
                    Res.string.review_day_skipped
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Numbers(state: DayReviewUiState) {
    val summary = state.summary
    SectionHeader(stringResource(Res.string.review_numbers))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            if (summary.planned.isNotEmpty()) {
                Stat(stringResource(Res.string.review_plan_done, summary.plannedDone, summary.planned.size))
            }
            Stat(stringResource(Res.string.review_tracked, durationText(summary.trackedMinutes)))
            if (summary.focusMinutes >
                0
            ) {
                Stat(stringResource(Res.string.review_focus, durationText(summary.focusMinutes)))
            }
            if (summary.interruptions > 0) Stat(stringResource(Res.string.review_interruptions, summary.interruptions))
            if (summary.routinesExpected > 0) {
                Stat(stringResource(Res.string.review_routines, summary.routinesDone, summary.routinesExpected))
            }
        }
        summary.realismPercent?.let {
            Text(stringResource(Res.string.review_realism, it), style = MaterialTheme.typography.bodyMedium)
        }
        summary.estimatePercent?.let {
            Text(stringResource(Res.string.review_estimates, it), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Stat(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        modifier =
            Modifier
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun TaskRow(task: ReviewTask, onOpen: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onOpen)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = stringResource(if (task.done) Res.string.review_done else Res.string.review_not_done),
            tint = if (task.done) AppTheme.semanticColors.positive else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            task.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
private fun Line(title: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tomorrow(profile: DayProfile, onProfile: (DayProfile) -> Unit, onOpenPlanner: () -> Unit) {
    SectionHeader(stringResource(Res.string.review_section_tomorrow))
    Text(
        stringResource(Res.string.planner_profile),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        DayProfile.entries.forEach { option ->
            FilterChip(
                selected = option == profile,
                onClick = { onProfile(option) },
                label = { Text(stringResource(option.label())) },
            )
        }
        TextButton(onClick = onOpenPlanner) { Text(stringResource(Res.string.review_open_planner)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Feeling(saved: PlanReview?, onClose: (Int?, String) -> Unit, onSkip: () -> Unit) {
    var rating by rememberSaveable(saved) { mutableStateOf(saved?.rating) }
    var note by rememberSaveable(saved) { mutableStateOf(saved?.note.orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SectionHeader(stringResource(Res.string.review_section_feeling))
        Text(stringResource(Res.string.review_rating), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            (PlanReview.MIN_RATING..PlanReview.MAX_RATING).forEach { value ->
                FilterChip(
                    selected = rating == value,
                    onClick = { rating = if (rating == value) null else value },
                    label = { Text(value.toString()) },
                )
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(Res.string.review_note)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { onClose(rating, note) }) { Text(stringResource(Res.string.review_close)) }
            if (saved == null) OutlinedButton(onClick = onSkip) { Text(stringResource(Res.string.review_skip)) }
        }
    }
}
