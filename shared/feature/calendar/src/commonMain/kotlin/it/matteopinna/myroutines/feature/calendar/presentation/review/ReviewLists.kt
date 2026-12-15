package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.domain.review.DaySummary
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewTask
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.review_choose
import it.matteopinna.myroutines.feature.calendar.resources.review_estimate_row
import it.matteopinna.myroutines.feature.calendar.resources.review_mark_done
import it.matteopinna.myroutines.feature.calendar.resources.review_move_all
import it.matteopinna.myroutines.feature.calendar.resources.review_move_tomorrow
import it.matteopinna.myroutines.feature.calendar.resources.review_section_estimates
import it.matteopinna.myroutines.feature.calendar.resources.review_section_missed
import it.matteopinna.myroutines.feature.calendar.resources.review_section_planned
import it.matteopinna.myroutines.feature.calendar.resources.review_section_spontaneous
import it.matteopinna.myroutines.feature.calendar.resources.review_section_unplanned_done
import it.matteopinna.myroutines.feature.calendar.resources.review_skip_task
import it.matteopinna.myroutines.feature.calendar.resources.review_unplan
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What happened in the day, one card for each list. */
internal fun LazyListScope.reviewLists(
    summary: DaySummary,
    viewModel: DayReviewViewModel,
    onOpenTask: (String) -> Unit,
) {
    if (summary.missed.isNotEmpty()) item(key = "missed") { Missed(summary, viewModel, onOpenTask) }
    if (summary.planned.isNotEmpty()) {
        item(key = "planned") {
            ReviewSection(stringResource(Res.string.review_section_planned)) {
                Divided(summary.planned) { task -> TaskRow(task, onOpen = { onOpenTask(task.id) }) }
            }
        }
    }
    if (summary.unplannedDone.isNotEmpty()) {
        item(key = "unplanned") {
            ReviewSection(stringResource(Res.string.review_section_unplanned_done)) {
                Divided(summary.unplannedDone) { task -> TaskRow(task, onOpen = { onOpenTask(task.id) }) }
            }
        }
    }
    if (summary.spontaneous.isNotEmpty()) {
        item(key = "spontaneous") {
            ReviewSection(stringResource(Res.string.review_section_spontaneous)) {
                Divided(summary.spontaneous) { Line(it.title, durationText(it.minutes)) }
            }
        }
    }
    if (summary.estimates.isNotEmpty()) {
        item(key = "estimates") {
            ReviewSection(stringResource(Res.string.review_section_estimates)) {
                Divided(summary.estimates) { check ->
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
        }
    }
}

@Composable
private fun Missed(summary: DaySummary, viewModel: DayReviewViewModel, onOpenTask: (String) -> Unit) {
    ReviewSection(
        title = stringResource(Res.string.review_section_missed),
        action = {
            TextButton(onClick = { viewModel.moveToTomorrow(summary.missed) }) {
                Text(stringResource(Res.string.review_move_all))
            }
        },
    ) {
        Divided(summary.missed) { task ->
            TaskRow(task, onOpen = { onOpenTask(task.id) }) {
                ChooseMenu(task, viewModel, onOpenTask)
            }
        }
    }
}

/** What to do with a task that was not done: it is done after all, moves to tomorrow, is skipped or leaves the plan. */
@Composable
private fun ChooseMenu(task: ReviewTask, viewModel: DayReviewViewModel, onOpenTask: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(stringResource(Res.string.review_choose)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Choice(Res.string.review_mark_done) {
                open = false
                viewModel.complete(task, onOpenTask)
            }
            Choice(Res.string.review_move_tomorrow) {
                open = false
                viewModel.moveToTomorrow(listOf(task))
            }
            Choice(Res.string.review_skip_task) {
                open = false
                viewModel.skipTask(task)
            }
            if (task.plannedDate != null) {
                Choice(Res.string.review_unplan) {
                    open = false
                    viewModel.unplan(task)
                }
            }
        }
    }
}

@Composable
private fun Choice(label: StringResource, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}
