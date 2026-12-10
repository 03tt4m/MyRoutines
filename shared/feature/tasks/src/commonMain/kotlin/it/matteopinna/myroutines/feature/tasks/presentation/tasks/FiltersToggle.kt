package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_filters
import org.jetbrains.compose.resources.stringResource

/** Filters in effect beyond the status row: context and energy, schedule and effort, custom fields. */
internal fun TasksUiState.extraFilterCount(): Int =
    listOf(activeSavedView != null, view != TaskView.ALL, filter != null, fit.isActive, schedule.isActive)
        .count { it } + customFieldFilters.selected.size

/** The "Filtri" button of the mockups, with the number of filters in effect; it opens the extra rows. */
@Composable
internal fun FiltersToggle(count: Int, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.tasks_filters))
            if (count > 0) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}
