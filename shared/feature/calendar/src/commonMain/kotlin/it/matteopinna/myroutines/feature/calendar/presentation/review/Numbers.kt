package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewTask
import it.matteopinna.myroutines.feature.calendar.presentation.planner.durationText
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.review_day_closed
import it.matteopinna.myroutines.feature.calendar.resources.review_day_skipped
import it.matteopinna.myroutines.feature.calendar.resources.review_done
import it.matteopinna.myroutines.feature.calendar.resources.review_estimates
import it.matteopinna.myroutines.feature.calendar.resources.review_focus
import it.matteopinna.myroutines.feature.calendar.resources.review_interruptions
import it.matteopinna.myroutines.feature.calendar.resources.review_not_done
import it.matteopinna.myroutines.feature.calendar.resources.review_numbers
import it.matteopinna.myroutines.feature.calendar.resources.review_plan_done
import it.matteopinna.myroutines.feature.calendar.resources.review_realism
import it.matteopinna.myroutines.feature.calendar.resources.review_routines
import it.matteopinna.myroutines.feature.calendar.resources.review_tracked
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SavedStatus(saved: PlanReview) {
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
internal fun Numbers(state: DayReviewUiState) {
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
internal fun TaskRow(task: ReviewTask, onOpen: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onOpen)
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
internal fun Line(title: String, detail: String) {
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
