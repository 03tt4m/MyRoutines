package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.core.work.TimeLeft
import it.matteopinna.myroutines.core.work.expectedMinutes
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskDetails
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_remaining
import it.matteopinna.myroutines.feature.tasks.resources.editor_remaining_hint
import it.matteopinna.myroutines.feature.tasks.resources.editor_remaining_written
import it.matteopinna.myroutines.feature.tasks.resources.editor_time_tracked
import org.jetbrains.compose.resources.stringResource

/**
 * Time already in the Activity Ledger and time still to spend (ADR 0022). Shown once there is something to
 * count from: an estimate, ledger time or a value written earlier.
 */
@Composable
internal fun TimeLeftBlock(task: Task, details: TaskDetails, onChange: (TaskDetails) -> Unit) {
    val estimate = expectedMinutes(details.estimateMinutes, details.estimateMinMinutes, details.estimateMaxMinutes)
    val left = task.timeLeft.afterWriting(details.remainingMinutes)
    val remaining = left.remaining(estimate)
    if (remaining == null && left.trackedMinutes == 0) return
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        if (left.trackedMinutes > 0) {
            Text(
                stringResource(Res.string.editor_time_tracked, hoursAndMinutes(left.trackedMinutes)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        remaining?.let {
            Text(
                stringResource(Res.string.editor_remaining, hoursAndMinutes(it)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        DurationField(
            label = stringResource(Res.string.editor_remaining_written),
            minutes = details.remainingMinutes,
            onMinutes = { onChange(details.copy(remainingMinutes = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        HintText(stringResource(Res.string.editor_remaining_hint))
    }
}

/** A value not saved yet counts from the ledger time of now, as it will once stored. */
private fun TimeLeft.afterWriting(written: Int?): TimeLeft =
    if (written == writtenMinutes) this else copy(writtenMinutes = written, writtenAtTracked = trackedMinutes)
