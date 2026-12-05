package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.RiskLevel
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.risk_at_risk
import it.matteopinna.myroutines.feature.goals.resources.risk_done
import it.matteopinna.myroutines.feature.goals.resources.risk_no_data
import it.matteopinna.myroutines.feature.goals.resources.risk_off_track
import it.matteopinna.myroutines.feature.goals.resources.risk_on_track
import it.matteopinna.myroutines.feature.goals.resources.risk_open_ended
import it.matteopinna.myroutines.feature.goals.resources.risk_too_early
import org.jetbrains.compose.resources.StringResource

/** The badge of a goal: its risk while active, its state otherwise. */
fun GoalStatus.badge(): StringResource =
    if (goal.state != GoalState.ACTIVE) {
        goal.state.label()
    } else {
        when (risk.level) {
            RiskLevel.DONE -> Res.string.risk_done
            RiskLevel.ON_TRACK -> Res.string.risk_on_track
            RiskLevel.AT_RISK -> Res.string.risk_at_risk
            RiskLevel.OFF_TRACK -> Res.string.risk_off_track
            RiskLevel.TOO_EARLY -> Res.string.risk_too_early
            RiskLevel.OPEN_ENDED -> Res.string.risk_open_ended
            RiskLevel.NO_DATA -> Res.string.risk_no_data
            RiskLevel.INACTIVE -> goal.state.label()
        }
    }

@Composable
fun RiskLevel.color(): Color {
    val semantic = AppTheme.semanticColors
    return when (this) {
        RiskLevel.DONE, RiskLevel.ON_TRACK -> semantic.positive
        RiskLevel.AT_RISK -> semantic.warning
        RiskLevel.OFF_TRACK -> semantic.negative
        else -> semantic.neutral
    }
}
