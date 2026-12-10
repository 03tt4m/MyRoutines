package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.domain.review.DaySummary
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.review_estimate_row
import it.matteopinna.myroutines.feature.calendar.resources.review_move_all
import it.matteopinna.myroutines.feature.calendar.resources.review_move_tomorrow
import it.matteopinna.myroutines.feature.calendar.resources.review_section_estimates
import it.matteopinna.myroutines.feature.calendar.resources.review_section_missed
import it.matteopinna.myroutines.feature.calendar.resources.review_section_planned
import it.matteopinna.myroutines.feature.calendar.resources.review_section_spontaneous
import it.matteopinna.myroutines.feature.calendar.resources.review_section_unplanned_done
import it.matteopinna.myroutines.feature.calendar.resources.review_unplan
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

@androidx.compose.runtime.Composable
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
                TextButton(onClick = { viewModel.moveToTomorrow(listOf(task)) }) {
                    Text(stringResource(Res.string.review_move_tomorrow))
                }
                if (task.plannedDate != null) {
                    TextButton(onClick = { viewModel.unplan(task) }) { Text(stringResource(Res.string.review_unplan)) }
                }
            }
        }
    }
}
