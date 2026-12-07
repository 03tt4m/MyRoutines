package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.PlanPhase
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.kind_break
import it.matteopinna.myroutines.feature.timer.resources.kind_long_break
import it.matteopinna.myroutines.feature.timer.resources.mode_countdown
import it.matteopinna.myroutines.feature.timer.resources.mode_intervals
import it.matteopinna.myroutines.feature.timer.resources.mode_stopwatch
import it.matteopinna.myroutines.feature.timer.resources.plan_rest_label
import it.matteopinna.myroutines.feature.timer.resources.plan_work_label
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_cycle
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun TimerCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(AppTheme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
internal fun kindLabel(session: TimerSession, now: Instant): String =
    when (session.kind) {
        TimerKind.STOPWATCH -> {
            stringResource(Res.string.mode_stopwatch)
        }

        TimerKind.COUNTDOWN -> {
            stringResource(Res.string.mode_countdown)
        }

        TimerKind.POMODORO_WORK -> {
            stringResource(
                Res.string.pomodoro_cycle,
                session.pomodoro.cycleInSet(session.cycle ?: 1),
                session.pomodoro.cyclesBeforeLongBreak,
            )
        }

        TimerKind.POMODORO_BREAK -> {
            stringResource(Res.string.kind_break)
        }

        TimerKind.POMODORO_LONG_BREAK -> {
            stringResource(Res.string.kind_long_break)
        }

        TimerKind.INTERVALS, TimerKind.PROGRESSIVE -> {
            val position = session.planPositionAt(now)
            when {
                position == null -> {
                    stringResource(Res.string.mode_intervals)
                }

                position.segment.phase == PlanPhase.WORK -> {
                    stringResource(Res.string.plan_work_label, position.segment.round, position.rounds)
                }

                else -> {
                    stringResource(Res.string.plan_rest_label, position.segment.round, position.rounds)
                }
            }
        }
    }
