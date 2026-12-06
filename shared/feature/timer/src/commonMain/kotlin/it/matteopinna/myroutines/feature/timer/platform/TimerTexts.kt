package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.PlanPhase
import it.matteopinna.myroutines.feature.timer.domain.PlanPosition
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.presentation.shortDurationText
import it.matteopinna.myroutines.feature.timer.presentation.timeText
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.alert_break_done
import it.matteopinna.myroutines.feature.timer.resources.alert_break_done_text
import it.matteopinna.myroutines.feature.timer.resources.alert_countdown_done
import it.matteopinna.myroutines.feature.timer.resources.alert_countdown_done_text
import it.matteopinna.myroutines.feature.timer.resources.alert_plan_done
import it.matteopinna.myroutines.feature.timer.resources.alert_plan_done_text
import it.matteopinna.myroutines.feature.timer.resources.alert_plan_rest
import it.matteopinna.myroutines.feature.timer.resources.alert_plan_rest_text
import it.matteopinna.myroutines.feature.timer.resources.alert_plan_work
import it.matteopinna.myroutines.feature.timer.resources.alert_plan_work_text
import it.matteopinna.myroutines.feature.timer.resources.alert_work_done
import it.matteopinna.myroutines.feature.timer.resources.alert_work_done_text
import it.matteopinna.myroutines.feature.timer.resources.kind_break
import it.matteopinna.myroutines.feature.timer.resources.kind_long_break
import it.matteopinna.myroutines.feature.timer.resources.mode_countdown
import it.matteopinna.myroutines.feature.timer.resources.mode_intervals
import it.matteopinna.myroutines.feature.timer.resources.mode_stopwatch
import it.matteopinna.myroutines.feature.timer.resources.notice_ends_at
import it.matteopinna.myroutines.feature.timer.resources.notice_since
import it.matteopinna.myroutines.feature.timer.resources.notice_target_at
import it.matteopinna.myroutines.feature.timer.resources.overtime
import it.matteopinna.myroutines.feature.timer.resources.paused
import it.matteopinna.myroutines.feature.timer.resources.plan_rest_label
import it.matteopinna.myroutines.feature.timer.resources.plan_work_label
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_cycle
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/** Texts for notifications and the tray, outside composition. */
object TimerTexts {
    suspend fun kindLabel(session: TimerSession, now: Instant): String =
        when (session.kind) {
            TimerKind.STOPWATCH -> {
                getString(Res.string.mode_stopwatch)
            }

            TimerKind.COUNTDOWN -> {
                getString(Res.string.mode_countdown)
            }

            TimerKind.POMODORO_WORK -> {
                getString(
                    Res.string.pomodoro_cycle,
                    session.pomodoro.cycleInSet(session.cycle ?: 1),
                    session.pomodoro.cyclesBeforeLongBreak,
                )
            }

            TimerKind.POMODORO_BREAK -> {
                getString(Res.string.kind_break)
            }

            TimerKind.POMODORO_LONG_BREAK -> {
                getString(Res.string.kind_long_break)
            }

            TimerKind.INTERVALS, TimerKind.PROGRESSIVE -> {
                val position = session.planPositionAt(now)
                when {
                    position == null -> {
                        getString(Res.string.mode_intervals)
                    }

                    position.segment.phase == PlanPhase.WORK -> {
                        getString(Res.string.plan_work_label, position.segment.round, position.rounds)
                    }

                    else -> {
                        getString(Res.string.plan_rest_label, position.segment.round, position.rounds)
                    }
                }
            }
        }

    /** Title shown first: the session name, or its kind when unnamed. */
    suspend fun headline(session: TimerSession, now: Instant): String =
        session.title.ifBlank { kindLabel(session, now) }

    /** A line that stays true without ticking: "Finisce alle 10:25", "In corso dalle 9:40". */
    suspend fun status(session: TimerSession, now: Instant, zone: TimeZone): String {
        val targetAt = session.targetAt()
        return when {
            session.isPaused -> getString(Res.string.paused)
            targetAt == null -> getString(Res.string.notice_since, timeText(session.startedAt, zone))
            session.autoEnd -> getString(Res.string.notice_ends_at, timeText(targetAt, zone))
            targetAt > now -> getString(Res.string.notice_target_at, timeText(targetAt, zone))
            else -> getString(Res.string.overtime)
        }
    }

    /** Title and text of the alert at a change of phase of an interval or progressive timer. */
    suspend fun phaseAlert(position: PlanPosition): Pair<String, String> {
        val length = shortDurationText(position.segment.duration)
        return if (position.segment.phase == PlanPhase.WORK) {
            getString(Res.string.alert_plan_work) to
                getString(Res.string.alert_plan_work_text, position.segment.round, position.rounds, length)
        } else {
            getString(Res.string.alert_plan_rest) to getString(Res.string.alert_plan_rest_text, length)
        }
    }

    /** Title and text of the alert when the target is reached; [rounds] is the plan's, for its last alert. */
    suspend fun alert(kind: TimerKind, targetMinutes: Long, rounds: Int = 0): Pair<String, String> =
        when (kind) {
            TimerKind.INTERVALS, TimerKind.PROGRESSIVE -> {
                getString(Res.string.alert_plan_done) to getString(Res.string.alert_plan_done_text, rounds)
            }

            TimerKind.POMODORO_WORK -> {
                getString(Res.string.alert_work_done) to
                    getString(Res.string.alert_work_done_text, targetMinutes.toInt())
            }

            TimerKind.POMODORO_BREAK, TimerKind.POMODORO_LONG_BREAK -> {
                getString(Res.string.alert_break_done) to getString(Res.string.alert_break_done_text)
            }

            TimerKind.COUNTDOWN, TimerKind.STOPWATCH -> {
                getString(Res.string.alert_countdown_done) to
                    getString(Res.string.alert_countdown_done_text, targetMinutes.toInt())
            }
        }
}
