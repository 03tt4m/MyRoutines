package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.PriorityLevel
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.level_critical
import it.matteopinna.myroutines.feature.calendar.resources.level_high
import it.matteopinna.myroutines.feature.calendar.resources.level_low
import it.matteopinna.myroutines.feature.calendar.resources.level_medium
import it.matteopinna.myroutines.feature.calendar.resources.level_unranked
import it.matteopinna.myroutines.feature.calendar.resources.level_very_high
import it.matteopinna.myroutines.feature.calendar.resources.level_very_low
import org.jetbrains.compose.resources.StringResource

internal fun PriorityLevel.label(): StringResource =
    when (this) {
        PriorityLevel.UNRANKED -> Res.string.level_unranked
        PriorityLevel.VERY_LOW -> Res.string.level_very_low
        PriorityLevel.LOW -> Res.string.level_low
        PriorityLevel.MEDIUM -> Res.string.level_medium
        PriorityLevel.HIGH -> Res.string.level_high
        PriorityLevel.VERY_HIGH -> Res.string.level_very_high
        PriorityLevel.CRITICAL -> Res.string.level_critical
    }

@Composable
internal fun PriorityLevel.color(): Color =
    when (this) {
        PriorityLevel.UNRANKED, PriorityLevel.VERY_LOW -> MaterialTheme.colorScheme.onSurfaceVariant
        PriorityLevel.LOW -> AppTheme.semanticColors.positive
        PriorityLevel.MEDIUM -> MaterialTheme.colorScheme.primary
        PriorityLevel.HIGH, PriorityLevel.VERY_HIGH -> AppTheme.semanticColors.warning
        PriorityLevel.CRITICAL -> AppTheme.semanticColors.negative
    }
