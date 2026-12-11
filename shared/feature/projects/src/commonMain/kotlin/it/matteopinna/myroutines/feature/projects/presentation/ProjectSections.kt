package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** One chip per view, scrolled sideways on narrow windows. */
@Composable
internal fun ProjectSectionTabs(selected: ProjectSection, onSelect: (ProjectSection) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        ProjectSection.entries.forEach { section ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = section == selected,
                onClick = { onSelect(section) },
                label = { Text(stringResource(section.label)) },
            )
        }
    }
}
