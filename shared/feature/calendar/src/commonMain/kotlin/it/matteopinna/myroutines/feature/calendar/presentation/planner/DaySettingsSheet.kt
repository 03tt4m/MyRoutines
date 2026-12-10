package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_availability
import org.jetbrains.compose.resources.stringResource

/** What describes the day, out of the way of its timeline: hours, rest, travel, situation, routines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DaySettingsSheet(
    current: PlannerUiState,
    viewModel: PlannerViewModel,
    onOpenRun: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    travel: TravelProposals,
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
            HoursAndRest(current, viewModel.settings::setHours, viewModel.settings::setRest)
            TextButton(onClick = { editingAvailability = true }) {
                Text(stringResource(Res.string.planner_availability))
            }
            ConfirmPlanButton(current, viewModel.schedule::confirmAll)
            TravelCard(current, travel, viewModel.settings::setSituation)
            SituationRow(current.situation, viewModel.settings::setSituation)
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
            initial = current.availability,
            onDismiss = { editingAvailability = false },
            onSave = {
                editingAvailability = false
                viewModel.settings.saveAvailability(current.profile, it)
            },
        )
    }
}
