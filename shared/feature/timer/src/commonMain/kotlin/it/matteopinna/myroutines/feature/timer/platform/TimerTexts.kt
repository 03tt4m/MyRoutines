package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.presentation.timeText
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.alert_break_done
import it.matteopinna.myroutines.feature.timer.resources.alert_break_done_text
import it.matteopinna.myroutines.feature.timer.resources.alert_countdown_done
import it.matteopinna.myroutines.feature.timer.resources.alert_countdown_done_text
import it.matteopinna.myroutines.feature.timer.resources.alert_work_done
import it.matteopinna.myroutines.feature.timer.resources.alert_work_done_text
import it.matteopinna.myroutines.feature.timer.resources.kind_break
import it.matteopinna.myroutines.feature.timer.resources.kind_long_break
import it.matteopinna.myroutines.feature.timer.resources.mode_countdown
import it.matteopinna.myroutines.feature.timer.resources.mode_stopwatch
import it.matteopinna.myroutines.feature.timer.resources.notice_ends_at
import it.matteopinna.myroutines.feature.timer.resources.notice_since
import it.matteopinna.myroutines.feature.timer.resources.notice_target_at
import it.matteopinna.myroutines.feature.timer.resources.overtime
import it.matteopinna.myroutines.feature.timer.resources.paused
import it.matteopinna.myroutines.feature.timer.resources.pomodoro_cycle
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/** Texts for notifications and the tray, outside composition. */
object TimerTexts {
    suspend fun kindLabel(session: TimerSession, pomodoro: PomodoroSettings): String =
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
                    pomodoro.cycleInSet(session.cycle ?: 1),
                    pomodoro.cyclesBeforeLongBreak,
                )
            }

            TimerKind.POMODORO_BREAK -> {
                getString(Res.string.kind_break)
            }

            TimerKind.POMODORO_LONG_BREAK -> {
                getString(Res.string.kind_long_break)
            }
        }

    /** Title shown first: the session name, or its kind when unnamed. */
    suspend fun headline(session: TimerSession, pomodoro: PomodoroSettings): String =
        session.title.ifBlank { kindLabel(session, pomodoro) }

    /** A line that stays true without ticking: "Finisce alle 10:25", "In corso dalle 9:40". */
    suspend fun status(session: TimerSession, now: Instant): String {
        val targetAt = session.targetAt()
        return when {
            session.isPaused -> getString(Res.string.paused)
            targetAt == null -> getString(Res.string.notice_since, timeText(session.startedAt))
            session.kind.endsAtTarget -> getString(Res.string.notice_ends_at, timeText(targetAt))
            targetAt > now -> getString(Res.string.notice_target_at, timeText(targetAt))
            else -> getString(Res.string.overtime)
        }
    }

    /** Title and text of the alert when the target is reached. */
    suspend fun alert(kind: TimerKind, targetMinutes: Long): Pair<String, String> =
        when (kind) {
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
