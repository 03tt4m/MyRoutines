package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.presentation.longLabel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.review_empty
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
                        textAlign = TextAlign.End,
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
    reviewLists(summary, viewModel, onOpenTask)
    item(key = "tomorrow") { Tomorrow(onOpenPlanner) }
    item(key = "feeling-${state.day}") { Feeling(state.saved, onClose = viewModel::close, onSkip = viewModel::skip) }
}
