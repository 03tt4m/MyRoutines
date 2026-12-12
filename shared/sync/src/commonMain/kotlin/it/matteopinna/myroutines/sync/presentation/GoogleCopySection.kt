package it.matteopinna.myroutines.sync.presentation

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
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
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

/** "Calendario generale": where internal events go and which devices copy them (ADR 0008, step 22e). */
@Composable
internal fun GoogleCopySection(calendars: List<Google_calendar>) {
    val viewModel = koinViewModel<GoogleCopyViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    var editRules by rememberSaveable { mutableStateOf(false) }
    var editCalendars by rememberSaveable { mutableStateOf(false) }
    val destinations = calendars.filter { it.access_role == "owner" || it.access_role == "writer" }

    CopyGeneralCard(
        state,
        destinations,
        viewModel,
        onEditRules = { editRules = true },
        onEditCalendars = { editCalendars = true },
        onRemoveCopies = { confirmRemove = true },
    )
    TaskEventsSection(destinations)
    CopyDevicesSection(state, viewModel)
    CopyDialogs(
        state,
        destinations,
        viewModel,
        editRules,
        editCalendars,
        confirmRemove,
        onDismiss = {
            editRules = false
            editCalendars = false
            confirmRemove = false
        },
        onConfirmRemove = {
            confirmRemove = false
            viewModel.removeCopies()
        },
    )
}

@Composable
private fun CopyGeneralCard(
    state: CopyState,
    destinations: List<Google_calendar>,
    viewModel: GoogleCopyViewModel,
    onEditRules: () -> Unit,
    onEditCalendars: () -> Unit,
    onRemoveCopies: () -> Unit,
) {
    SettingsHeading(stringResource(Res.string.copy_title))
    SectionCard {
        Hint(stringResource(Res.string.copy_hint))
        CopyDestinationChips(destinations, state.calendarId, viewModel::setCalendar)
        if (state.calendarId.isNotBlank()) {
            CopySwitchRow(stringResource(Res.string.copy_blocks), state.blocks, viewModel::setBlocks)
            CopySwitchRow(stringResource(Res.string.copy_routines), state.routines, viewModel::setRoutines)
            TripCopyChoices(destinations, state, viewModel::setTravelCalendar, viewModel::setTravelColor)
        }
        CopyRoutingActions(state, onEditRules, onEditCalendars)
        CopyStatus(state, onRemoveCopies)
    }
}

@Composable
private fun CopyRoutingActions(state: CopyState, onEditRules: () -> Unit, onEditCalendars: () -> Unit) {
    if (state.calendarId.isBlank() && state.taskCalendarId.isBlank()) return
    TextButton(onClick = onEditRules) { Text(stringResource(Res.string.copy_rule_rules)) }
    TextButton(onClick = onEditCalendars) { Text(stringResource(Res.string.copy_category_calendars)) }
}

@Composable
private fun CopyStatus(state: CopyState, onRemoveCopies: () -> Unit) {
    if (state.copies > 0) Hint(stringResource(Res.string.copy_count, state.copies.toInt()))
    if (state.cleaning) Hint(stringResource(Res.string.copy_cleaning))
    if (state.copies > 0 && !state.cleaning) {
        TextButton(onClick = onRemoveCopies) { Text(stringResource(Res.string.copy_remove)) }
    }
}

@Composable
private fun CopyDevicesSection(state: CopyState, viewModel: GoogleCopyViewModel) {
    if ((state.calendarId.isBlank() && state.taskCalendarId.isBlank()) || state.devices.isEmpty()) return
    CopyDevicesCard(state, onTimeout = viewModel::setTimeout)
}

@Composable
private fun CopyDialogs(
    state: CopyState,
    destinations: List<Google_calendar>,
    viewModel: GoogleCopyViewModel,
    editRules: Boolean,
    editCalendars: Boolean,
    confirmRemove: Boolean,
    onDismiss: () -> Unit,
    onConfirmRemove: () -> Unit,
) {
    if (editRules) {
        CopyRulesDialog(
            state = state,
            onCategoryRule = viewModel::setCategoryRule,
            onProjectRule = viewModel::setProjectRule,
            onDismiss = onDismiss,
        )
    }
    if (editCalendars) {
        CategoryCalendarsDialog(state, destinations, viewModel::setCategoryCalendar, onDismiss)
    }
    if (confirmRemove) {
        RemoveCopiesDialog(state.copies.toInt(), onDismiss = onDismiss, onConfirm = onConfirmRemove)
    }
}
