package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.projects.domain.ProjectDay
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.calendar_day_count
import org.jetbrains.compose.resources.stringResource

private const val MAX_DOTS = 3

@Composable
internal fun DayCell(
    day: ProjectDay,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description =
        if (day.isEmpty) {
            day.date.day.toString()
        } else {
            "${day.date.day}, " +
                stringResource(Res.string.calendar_day_count, day.count)
        }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow)
            .then(if (isToday) Modifier.border(1.dp, colors.primary, MaterialTheme.shapes.small) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                day.date.day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (inMonth) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.5f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(minOf(day.count, MAX_DOTS)) { index ->
                    val isMilestone = index < day.milestones.size
                    Box(
                        Modifier
                            .padding(top = 1.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isMilestone) colors.tertiary else colors.primary),
                    )
                }
            }
        }
    }
}
