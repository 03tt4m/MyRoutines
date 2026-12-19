package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.calendar.CalendarPrivacy
import it.matteopinna.myroutines.sync.calendar.CalendarStatus
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_all_sent
import it.matteopinna.myroutines.sync.resources.calendar_copies_refused
import it.matteopinna.myroutines.sync.resources.calendar_disconnect
import it.matteopinna.myroutines.sync.resources.calendar_expired
import it.matteopinna.myroutines.sync.resources.calendar_pending
import it.matteopinna.myroutines.sync.resources.calendar_pending_read_only
import it.matteopinna.myroutines.sync.resources.calendar_planner
import it.matteopinna.myroutines.sync.resources.calendar_primary
import it.matteopinna.myroutines.sync.resources.calendar_privacy_busy
import it.matteopinna.myroutines.sync.resources.calendar_privacy_full
import it.matteopinna.myroutines.sync.resources.calendar_privacy_title
import it.matteopinna.myroutines.sync.resources.calendar_read_only
import it.matteopinna.myroutines.sync.resources.calendar_refresh
import it.matteopinna.myroutines.sync.resources.calendar_show
import it.matteopinna.myroutines.sync.resources.calendar_write
import it.matteopinna.myroutines.sync.resources.sync_last
import it.matteopinna.myroutines.sync.resources.sync_never
import it.matteopinna.myroutines.sync.resources.sync_problem_local
import it.matteopinna.myroutines.sync.resources.sync_problem_offline
import it.matteopinna.myroutines.sync.resources.sync_problem_server
import it.matteopinna.myroutines.sync.resources.sync_running
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Title(text: String) {
    SettingsHeading(text)
}

@Composable
internal fun StatusLines(status: CalendarStatus, pending: Long, blocked: Long) {
    Column(
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        val last = status.lastSuccessAt
        Hint(
            when {
                status.running -> stringResource(Res.string.sync_running)
                last == null -> stringResource(Res.string.sync_never)
                else -> stringResource(Res.string.sync_last, dateTime(last))
            },
        )
        Hint(
            if (pending > 0) {
                stringResource(Res.string.calendar_pending, pending.toInt())
            } else {
                stringResource(Res.string.calendar_all_sent)
            },
        )
        if (blocked > 0) Problem(stringResource(Res.string.calendar_pending_read_only))
        status.lastReport
            ?.copyRefused
            ?.takeIf {
                it > 0
            }?.let { Problem(stringResource(Res.string.calendar_copies_refused, it)) }
        when (status.problem) {
            SyncProblem.OFFLINE -> Problem(stringResource(Res.string.sync_problem_offline))

            SyncProblem.SIGNED_OUT -> Problem(stringResource(Res.string.calendar_expired))

            SyncProblem.SERVER, SyncProblem.QUOTA -> Problem(stringResource(Res.string.sync_problem_server))

            SyncProblem.LOCAL -> Problem(stringResource(Res.string.sync_problem_local))

            // Only the cloud sync can be reset.
            SyncProblem.CLOUD_RESET, null -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Actions(running: Boolean, onRefresh: () -> Unit, onDisconnect: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Button(onClick = onRefresh, enabled = !running) {
            if (running) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.calendar_refresh))
        }
        OutlinedButton(onClick = onDisconnect) {
            Icon(Icons.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.calendar_disconnect))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarRow(calendar: Google_calendar, viewModel: CalendarAccountViewModel) {
    val selected = calendar.selected == 1L
    val canWrite = calendar.access_role == "owner" || calendar.access_role == "writer"
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val color = calendar.color.toInt()
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (color == 0) MaterialTheme.colorScheme.primary else Color(color)),
            )
            Spacer(Modifier.width(8.dp))
            Text(calendar.title, style = MaterialTheme.typography.bodyLarge)
        }
        val notes =
            listOfNotNull(
                stringResource(Res.string.calendar_primary).takeIf { calendar.is_primary == 1L },
                stringResource(Res.string.calendar_read_only).takeIf { !canWrite },
            )
        if (notes.isNotEmpty()) Hint(notes.joinToString(" · "))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = selected,
                onClick = { viewModel.setOptions(calendar, selected = !selected) },
                label = { Text(stringResource(Res.string.calendar_show)) },
            )
            if (selected) {
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = calendar.in_planner == 1L,
                    onClick = { viewModel.setOptions(calendar, inPlanner = calendar.in_planner == 0L) },
                    label = { Text(stringResource(Res.string.calendar_planner)) },
                )
                if (canWrite) {
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = calendar.writable == 1L,
                        onClick = { viewModel.setOptions(calendar, writable = calendar.writable == 0L) },
                        label = { Text(stringResource(Res.string.calendar_write)) },
                    )
                }
            }
        }
        if (selected) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                CalendarPrivacy.entries.forEach { privacy ->
                    val label =
                        when (privacy) {
                            CalendarPrivacy.FULL -> Res.string.calendar_privacy_full
                            CalendarPrivacy.TITLE -> Res.string.calendar_privacy_title
                            CalendarPrivacy.BUSY -> Res.string.calendar_privacy_busy
                        }
                    FilterChip(
                        shape = MaterialTheme.shapes.small,
                        selected = calendar.privacy == privacy.name,
                        onClick = { viewModel.setOptions(calendar, privacy = privacy) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
    }
}
