package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme

/** What describes the day, out of the way of its timeline: profile, situation, kept-free times, routines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DaySettingsSheet(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    onOpenRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    onClose: () -> Unit,
) {
    var editingAvailability by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(AppTheme.spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            ProfileRow(current.profile, viewModel::setProfile, onEditAvailability = { editingAvailability = true })
            SituationRow(current.situation, viewModel::setSituation)
            BlockedHoursSection(current.blocked, viewModel::saveBlockedHours)
            RoutinePlannerPanel(
                routines = current.routines,
                isToday = current.day == current.today,
                onSelectVariant = viewModel::selectRoutineVariant,
                onStartRoutine = { routineId, variant -> viewModel.startRoutine(routineId, variant, onOpenRun) },
                onResumeRun = onOpenRun,
                onOpenRoutines = onOpenRoutines,
            )
        }
    }
    if (editingAvailability) {
        AvailabilityDialog(
            profile = current.profile,
            initial = current.availability,
            onDismiss = { editingAvailability = false },
            onSave = {
                editingAvailability = false
                viewModel.saveAvailability(current.profile, it)
            },
        )
    }
}
