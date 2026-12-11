package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.calendar_label_projects
import org.jetbrains.compose.resources.stringResource

/** The projects whose events take this label. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LabelProjectChips(projects: List<LabelProject>, chosen: Set<String>, onChange: (Set<String>) -> Unit) {
    if (projects.isEmpty()) return
    Hint(stringResource(Res.string.calendar_label_projects))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        projects.forEach { project ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = project.id in chosen,
                onClick = { onChange(if (project.id in chosen) chosen - project.id else chosen + project.id) },
                label = { Text(project.name) },
            )
        }
    }
}
