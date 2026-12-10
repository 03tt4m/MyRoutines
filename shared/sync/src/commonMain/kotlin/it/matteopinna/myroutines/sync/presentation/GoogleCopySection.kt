package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_blocks
import it.matteopinna.myroutines.sync.resources.copy_category_calendars
import it.matteopinna.myroutines.sync.resources.copy_cleaning
import it.matteopinna.myroutines.sync.resources.copy_count
import it.matteopinna.myroutines.sync.resources.copy_hint
import it.matteopinna.myroutines.sync.resources.copy_remove
import it.matteopinna.myroutines.sync.resources.copy_routines
import it.matteopinna.myroutines.sync.resources.copy_rule_rules
import it.matteopinna.myroutines.sync.resources.copy_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** "Copia su Google": where the internal events are copied and which device does it (ADR 0008, step 22e). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoogleCopySection(calendars: List<Google_calendar>) {
    val viewModel = koinViewModel<GoogleCopyViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    var editRules by rememberSaveable { mutableStateOf(false) }
    var editCalendars by rememberSaveable { mutableStateOf(false) }
    val destinations = calendars.filter { it.access_role == "owner" || it.access_role == "writer" }

    Text(
        stringResource(Res.string.copy_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SectionCard {
        Hint(stringResource(Res.string.copy_hint))
        CopyDestinationChips(destinations, state.calendarId, viewModel::setCalendar)
        if (state.calendarId.isNotBlank()) {
            CopySwitchRow(stringResource(Res.string.copy_blocks), state.blocks, viewModel::setBlocks)
            CopySwitchRow(stringResource(Res.string.copy_routines), state.routines, viewModel::setRoutines)
            TripCopyChoices(destinations, state, viewModel::setTravelCalendar, viewModel::setTravelColor)
            TextButton(onClick = { editRules = true }) {
                Text(stringResource(Res.string.copy_rule_rules))
            }
            TextButton(onClick = { editCalendars = true }) {
                Text(stringResource(Res.string.copy_category_calendars))
            }
        }
        if (state.copies > 0) Hint(stringResource(Res.string.copy_count, state.copies.toInt()))
        if (state.cleaning) Hint(stringResource(Res.string.copy_cleaning))
        if (state.copies > 0 && !state.cleaning) {
            TextButton(onClick = { confirmRemove = true }) { Text(stringResource(Res.string.copy_remove)) }
        }
    }

    TaskEventsSection(destinations)

    if (state.calendarId.isNotBlank() && state.devices.isNotEmpty()) {
        CopyDevicesCard(state, onMove = viewModel::move, onTimeout = viewModel::setTimeout)
    }

    if (editRules && state.calendarId.isNotBlank()) {
        CopyRulesDialog(
            state = state,
            onCategoryRule = viewModel::setCategoryRule,
            onProjectRule = viewModel::setProjectRule,
            onDismiss = { editRules = false },
        )
    }

    if (editCalendars && state.calendarId.isNotBlank()) {
        CategoryCalendarsDialog(state, destinations, viewModel::setCategoryCalendar) { editCalendars = false }
    }

    if (confirmRemove) {
        RemoveCopiesDialog(state.copies.toInt(), onDismiss = { confirmRemove = false }) {
            confirmRemove = false
            viewModel.removeCopies()
        }
    }
}
