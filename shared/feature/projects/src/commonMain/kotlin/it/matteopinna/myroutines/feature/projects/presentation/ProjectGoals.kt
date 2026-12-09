package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.projects.domain.LinkedGoal
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.docs_goals
import it.matteopinna.myroutines.feature.projects.resources.docs_goals_empty
import it.matteopinna.myroutines.feature.projects.resources.docs_open_goals
import org.jetbrains.compose.resources.stringResource

/** The goals that count this project. */
@Composable
internal fun ProjectGoals(goals: List<LinkedGoal>, onOpenGoals: () -> Unit) {
    SectionHeader(stringResource(Res.string.docs_goals))
    if (goals.isEmpty()) {
        Text(
            stringResource(Res.string.docs_goals_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    goals.forEach { goal ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
        ) {
            Icon(ProjectIcons.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(goal.title, style = MaterialTheme.typography.bodyLarge)
        }
    }
    TextButton(onClick = onOpenGoals) { Text(stringResource(Res.string.docs_open_goals)) }
}
