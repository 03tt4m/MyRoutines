package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.log_add
import it.matteopinna.myroutines.feature.timer.resources.log_corrected
import it.matteopinna.myroutines.feature.timer.resources.log_empty
import it.matteopinna.myroutines.feature.timer.resources.log_manual
import it.matteopinna.myroutines.feature.timer.resources.log_next_day
import it.matteopinna.myroutines.feature.timer.resources.log_paused
import it.matteopinna.myroutines.feature.timer.resources.log_previous_day
import it.matteopinna.myroutines.feature.timer.resources.log_routine
import it.matteopinna.myroutines.feature.timer.resources.log_title
import it.matteopinna.myroutines.feature.timer.resources.log_total
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.minutes

@Composable
internal fun ActivityLog(
    state: ActivityLogUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (Activity) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(stringResource(Res.string.log_title), Modifier.weight(1f))
            TextButton(onClick = onAdd) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.log_add), modifier = Modifier.padding(start = 4.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousDay) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(Res.string.log_previous_day),
                )
            }
            TextButton(onClick = onToday) {
                Text(shortDateLabel(state.day, state.today), style = MaterialTheme.typography.titleMedium)
            }
            IconButton(onClick = onNextDay, enabled = state.day < state.today) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(Res.string.log_next_day),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(Res.string.log_total, durationText(state.total)),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (state.entries.isEmpty()) {
            EmptyState(stringResource(Res.string.log_empty))
        } else {
            state.entries.forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActivityRow(entry, onClick = { onOpen(entry) })
            }
        }
    }
}

@Composable
private fun ActivityRow(activity: Activity, onClick: () -> Unit) {
    val zone = koinInject<ZoneProvider>().current()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(
                    min = 48.dp,
                ).clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
    ) {
        Text(
            "${timeText(activity.startedAt, zone)}–${timeText(activity.endedAt, zone)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.weight(1f)) {
            Text(
                activity.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val details = details(activity)
            if (details.isNotEmpty()) {
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(durationText(activity.duration), style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun details(activity: Activity): String {
    val parts = mutableListOf<String>()
    if (activity.outcome != ActivityOutcome.COMPLETED) parts += stringResource(activity.outcome.label())
    if (activity.pause >= 1.minutes) parts += stringResource(Res.string.log_paused, durationText(activity.pause))
    if (activity.source == ActivitySource.MANUAL) parts += stringResource(Res.string.log_manual)
    if (activity.source == ActivitySource.ROUTINE) parts += stringResource(Res.string.log_routine)
    if (activity.corrected) parts += stringResource(Res.string.log_corrected)
    return parts.joinToString(" · ")
}
