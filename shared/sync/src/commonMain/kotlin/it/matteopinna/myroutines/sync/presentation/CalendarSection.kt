package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.calendar_conflicts
import it.matteopinna.myroutines.sync.resources.calendar_conflicts_hint
import it.matteopinna.myroutines.sync.resources.calendar_list
import it.matteopinna.myroutines.sync.resources.calendar_list_empty
import it.matteopinna.myroutines.sync.resources.calendar_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Settings, "Google Calendar" (spec §8): connection on this device, calendars one by one, versions set aside. */
@Composable
fun CalendarSection(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<CalendarAccountViewModel>()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val calendars by viewModel.calendars.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val blocked by viewModel.blocked.collectAsStateWithLifecycle()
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
        CalendarAccountCard(
            status,
            pending,
            blocked,
            connecting,
            onConnect = { viewModel.connect(consent) },
            viewModel::refresh,
        ) {
            confirmDisconnect = true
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
                conflicts.forEach { conflict -> CalendarConflictItem(conflict, viewModel) }
            }
        }

        if (importedConflicts.isNotEmpty()) ImportedConflictsBlock(importedConflicts, viewModel)
    }

    if (confirmDisconnect) {
        DisconnectCalendarDialog(pending, onDismiss = { confirmDisconnect = false }) {
            confirmDisconnect = false
            viewModel.disconnect()
        }
    }
}
