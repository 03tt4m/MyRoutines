package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivityRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.error_forgotten_time
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** How a session ends: finishing, closing a forgotten one and the summary shown afterwards. */
internal class TimerEndings(
    private val timer: TimerRepository,
    private val activities: ActivityRepository,
    private val settings: KeyValueStore,
    private val clock: Clock,
    private val zones: ZoneProvider,
    private val local: MutableStateFlow<LocalState>,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    fun finish(session: TimerSession): Job = scope.launch { afterEnd(timer.finish(session.id)) }

    fun startBreak(session: TimerSession): Job = scope.launch { afterEnd(timer.startBreak(session.id)) }

    /** Ends a forgotten timer at the last time [time] came round, today or yesterday. */
    fun finishForgottenAt(session: TimerSession, time: LocalTime): Job =
        scope.launch {
            val zone = zones.current()
            val now = clock.now()
            val today = now.toLocalDateTime(zone).date
            var at = LocalDateTime(today, time).toInstant(zone)
            if (at > now) at = LocalDateTime(today.minus(DatePeriod(days = 1)), time).toInstant(zone)
            when (val outcome = timer.finishAt(session.id, at)) {
                is Outcome.Success -> showSummary(outcome.value)
                is Outcome.Failure -> queue.send(UserMessage(Res.string.error_forgotten_time))
            }
        }

    /** Ends another open session at its last command: no time is added for when nobody was looking (ADR 0009). */
    fun finishAtLastCommand(session: TimerSession): Job =
        scope.launch { afterEnd(timer.finishAt(session.id, session.lastEventAt)) }

    fun saveSummary(activity: Activity, outcome: ActivityOutcome, notes: String, hideFromNowOn: Boolean): Job =
        scope.launch {
            local.update { it.copy(summaryId = null) }
            if (hideFromNowOn) settings.put(KEY_SHOW_SUMMARY, "false")
            if (outcome != activity.outcome || notes != activity.notes) {
                queue.reportFailure(activities.annotate(activity.id, outcome, notes))
            }
        }

    fun dismissSummary() = local.update { it.copy(summaryId = null) }

    private suspend fun afterEnd(outcome: Outcome<String?>) {
        when (outcome) {
            is Outcome.Success -> showSummary(outcome.value)
            is Outcome.Failure -> queue.reportFailure(outcome)
        }
    }

    private suspend fun showSummary(activityId: String?) {
        if (activityId == null) return
        if (settings.observe(KEY_SHOW_SUMMARY).first() == "false") return
        local.update { it.copy(summaryId = activityId) }
    }

    private companion object {
        const val KEY_SHOW_SUMMARY = "timer.show_summary"
    }
}
