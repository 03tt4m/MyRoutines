package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.calendar.CalendarConflict
import it.matteopinna.myroutines.sync.calendar.CalendarPrivacy
import it.matteopinna.myroutines.sync.calendar.CalendarStatus
import it.matteopinna.myroutines.sync.calendar.ConflictReason
import it.matteopinna.myroutines.sync.calendar.GoogleImportConflict
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_all_sent
import it.matteopinna.myroutines.sync.resources.calendar_apply
import it.matteopinna.myroutines.sync.resources.calendar_conflict_deleted
import it.matteopinna.myroutines.sync.resources.calendar_conflict_edited
import it.matteopinna.myroutines.sync.resources.calendar_conflict_refused
import it.matteopinna.myroutines.sync.resources.calendar_conflicts
import it.matteopinna.myroutines.sync.resources.calendar_conflicts_hint
import it.matteopinna.myroutines.sync.resources.calendar_connect
import it.matteopinna.myroutines.sync.resources.calendar_connected_as
import it.matteopinna.myroutines.sync.resources.calendar_connecting
import it.matteopinna.myroutines.sync.resources.calendar_discard
import it.matteopinna.myroutines.sync.resources.calendar_disconnect
import it.matteopinna.myroutines.sync.resources.calendar_disconnect_pending
import it.matteopinna.myroutines.sync.resources.calendar_disconnect_text
import it.matteopinna.myroutines.sync.resources.calendar_disconnect_title
import it.matteopinna.myroutines.sync.resources.calendar_expired
import it.matteopinna.myroutines.sync.resources.calendar_hint
import it.matteopinna.myroutines.sync.resources.calendar_import_conflicts
import it.matteopinna.myroutines.sync.resources.calendar_import_conflicts_hint
import it.matteopinna.myroutines.sync.resources.calendar_import_google_version
import it.matteopinna.myroutines.sync.resources.calendar_import_keep_app
import it.matteopinna.myroutines.sync.resources.calendar_import_local_version
import it.matteopinna.myroutines.sync.resources.calendar_import_use_google
import it.matteopinna.myroutines.sync.resources.calendar_list
import it.matteopinna.myroutines.sync.resources.calendar_list_empty
import it.matteopinna.myroutines.sync.resources.calendar_not_configured
import it.matteopinna.myroutines.sync.resources.calendar_pending
import it.matteopinna.myroutines.sync.resources.calendar_planner
import it.matteopinna.myroutines.sync.resources.calendar_primary
import it.matteopinna.myroutines.sync.resources.calendar_privacy_busy
import it.matteopinna.myroutines.sync.resources.calendar_privacy_full
import it.matteopinna.myroutines.sync.resources.calendar_privacy_title
import it.matteopinna.myroutines.sync.resources.calendar_read_only
import it.matteopinna.myroutines.sync.resources.calendar_refresh
import it.matteopinna.myroutines.sync.resources.calendar_show
import it.matteopinna.myroutines.sync.resources.calendar_title
import it.matteopinna.myroutines.sync.resources.calendar_write
import it.matteopinna.myroutines.sync.resources.sync_cancel
import it.matteopinna.myroutines.sync.resources.sync_last
import it.matteopinna.myroutines.sync.resources.sync_never
import it.matteopinna.myroutines.sync.resources.sync_problem_local
import it.matteopinna.myroutines.sync.resources.sync_problem_offline
import it.matteopinna.myroutines.sync.resources.sync_problem_server
import it.matteopinna.myroutines.sync.resources.sync_running
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Settings, "Google Calendar" (spec §8): connection on this device, calendars one by one, versions set aside. */
@Composable
fun CalendarSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<CalendarAccountViewModel>()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val conflicts by viewModel.conflicts.collectAsStateWithLifecycle()
    val importedConflicts by viewModel.importedConflicts.collectAsStateWithLifecycle()
    val connecting by viewModel.connecting.collectAsStateWithLifecycle()
    val consent = rememberCalendarConsent()
    ShowMessages(viewModel.messages.messages)
    var confirmDisconnect by rememberSaveable { mutableStateOf(false) }
    val spacing = AppTheme.spacing

    Column(
        modifier.widthIn(max = LayoutWidths.contentMax).padding(top = spacing.sectionGap),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Title(stringResource(Res.string.calendar_title))
        SectionCard {
            val email = status.email
            when {
                !status.available -> {
                    Hint(stringResource(Res.string.calendar_not_configured))
                }

                email == null -> {
                    Hint(stringResource(Res.string.calendar_hint))
                    Button(onClick = { viewModel.connect(consent) }, enabled = !connecting) {
                        Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (connecting) Res.string.calendar_connecting else Res.string.calendar_connect,
                            ),
                        )
                    }
                }

                else -> {
                    Text(
                        stringResource(Res.string.calendar_connected_as, email),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    StatusLines(status, pending)
                    if (status.problem == SyncProblem.SIGNED_OUT) {
                        Button(onClick = { viewModel.connect(consent) }, enabled = !connecting) {
                            Text(stringResource(Res.string.calendar_connect))
                        }
                    }
                    Actions(
                        running = status.running,
                        onRefresh = viewModel::refresh,
                        onDisconnect = { confirmDisconnect = true },
                    )
                }
            }
        }

        if (status.email != null) {
            Title(stringResource(Res.string.calendar_list))
            SectionCard {
                if (calendars.isEmpty()) Hint(stringResource(Res.string.calendar_list_empty))
                calendars.forEach { calendar -> CalendarRow(calendar, viewModel) }
            }
            GoogleCopySection(calendars)
        }

        if (conflicts.isNotEmpty()) {
            Title(stringResource(Res.string.calendar_conflicts))
            SectionCard {
                Hint(stringResource(Res.string.calendar_conflicts_hint))
                conflicts.forEach { conflict ->
                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                        Text(conflict.title, style = MaterialTheme.typography.bodyLarge)
                        val reason =
                            when (conflict.reason) {
                                ConflictReason.EDITED_ON_GOOGLE -> Res.string.calendar_conflict_edited
                                ConflictReason.DELETED_ON_GOOGLE -> Res.string.calendar_conflict_deleted
                                ConflictReason.REFUSED_BY_GOOGLE -> Res.string.calendar_conflict_refused
                            }
                        Hint("${conflict.calendar} · ${stringResource(reason)}")
                        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                            TextButton(onClick = { viewModel.applyMine(conflict) }) {
                                Text(stringResource(Res.string.calendar_apply))
                            }
                            TextButton(onClick = { viewModel.discard(conflict) }) {
                                Text(stringResource(Res.string.calendar_discard))
                            }
                        }

                        if (importedConflicts.isNotEmpty()) {
                            Title(stringResource(Res.string.calendar_import_conflicts))
                            SectionCard {
                                Hint(stringResource(Res.string.calendar_import_conflicts_hint))
                                importedConflicts.forEach { conflict ->
                                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                                        Text(conflict.googleTitle, style = MaterialTheme.typography.bodyLarge)
                                        Hint(
                                            stringResource(
                                                Res.string.calendar_import_google_version,
                                                conflict.calendar,
                                                conflict.localTitle,
                                            ),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                                            TextButton(onClick = { viewModel.useImportedGoogleVersion(conflict) }) {
                                                Text(stringResource(Res.string.calendar_import_use_google))
                                            }
                                            TextButton(onClick = { viewModel.keepImportedAppVersion(conflict) }) {
                                                Text(stringResource(Res.string.calendar_import_keep_app))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(stringResource(Res.string.calendar_disconnect_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    Text(stringResource(Res.string.calendar_disconnect_text))
                    if (pending > 0) Text(stringResource(Res.string.calendar_disconnect_pending, pending.toInt()))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDisconnect = false
                    viewModel.disconnect()
                }) { Text(stringResource(Res.string.calendar_disconnect)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) { Text(stringResource(Res.string.sync_cancel)) }
            },
        )
    }
}

@Composable
private fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StatusLines(status: CalendarStatus, pending: Long) {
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
        when (status.problem) {
            SyncProblem.OFFLINE -> Problem(stringResource(Res.string.sync_problem_offline))
            SyncProblem.SIGNED_OUT -> Problem(stringResource(Res.string.calendar_expired))
            SyncProblem.SERVER, SyncProblem.QUOTA -> Problem(stringResource(Res.string.sync_problem_server))
            SyncProblem.LOCAL -> Problem(stringResource(Res.string.sync_problem_local))
            null -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(running: Boolean, onRefresh: () -> Unit, onDisconnect: () -> Unit) {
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
private fun CalendarRow(calendar: Google_calendar, viewModel: CalendarAccountViewModel) {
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
                selected = selected,
                onClick = { viewModel.setOptions(calendar, selected = !selected) },
                label = { Text(stringResource(Res.string.calendar_show)) },
            )
            if (selected) {
                FilterChip(
                    selected = calendar.in_planner == 1L,
                    onClick = { viewModel.setOptions(calendar, inPlanner = calendar.in_planner == 0L) },
                    label = { Text(stringResource(Res.string.calendar_planner)) },
                )
                if (canWrite) {
                    FilterChip(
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
                        selected = calendar.privacy == privacy.name,
                        onClick = { viewModel.setOptions(calendar, privacy = privacy) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
    }
}
