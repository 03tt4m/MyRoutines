package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.calendar.ConflictReason
import it.matteopinna.myroutines.sync.engine.SyncProblem
import it.matteopinna.myroutines.sync.resources.Res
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
import it.matteopinna.myroutines.sync.resources.calendar_hint
import it.matteopinna.myroutines.sync.resources.calendar_import_conflicts
import it.matteopinna.myroutines.sync.resources.calendar_import_conflicts_hint
import it.matteopinna.myroutines.sync.resources.calendar_import_google_version
import it.matteopinna.myroutines.sync.resources.calendar_import_keep_app
import it.matteopinna.myroutines.sync.resources.calendar_import_use_google
import it.matteopinna.myroutines.sync.resources.calendar_list
import it.matteopinna.myroutines.sync.resources.calendar_list_empty
import it.matteopinna.myroutines.sync.resources.calendar_not_configured
import it.matteopinna.myroutines.sync.resources.calendar_title
import it.matteopinna.myroutines.sync.resources.sync_cancel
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
