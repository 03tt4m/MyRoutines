package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Timer_session
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import it.matteopinna.myroutines.feature.timer.domain.EndedSession
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerEvent
import it.matteopinna.myroutines.feature.timer.domain.TimerEventKind
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerMath
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Shorter runs are taps by mistake: they end the timer but do not go to the ledger. */
private val MIN_LOGGED = 1.seconds

internal class SqlTimerRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ledger: LedgerWriter,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : TimerRepository {
    private val sessions = database.timerSessionQueries
    private val events = database.timerEventQueries

    // Every command also updates its session row, so watching timer_session is enough to see new events.
    override fun observeActive(): Flow<TimerSession?> =
        sessions
            .selectActive()
            .asFlow()
            .map { query -> query.executeAsOneOrNull()?.toDomain() }
            .flowOn(dispatchers.io)

    override fun observeLastEnded(): Flow<EndedSession?> =
        sessions
            .selectLastEnded()
            .asFlow()
            .map { query ->
                query.executeAsOneOrNull()?.let { row ->
                    EndedSession(
                        kind = TimerKind.fromStorage(row.kind),
                        title = row.title,
                        taskId = row.task_id,
                        seriesId = row.series_id,
                        endedAt = Instant.fromEpochMilliseconds(row.ended_at ?: row.updated_at),
                    )
                }
            }.flowOn(dispatchers.io)

    override suspend fun start(request: TimerRequest): Outcome<String> =
        writingOutcome {
            val active = sessions.selectActive().executeAsOneOrNull()
            if (active != null) {
                Outcome.Failure(AppError.Conflict("Timer ${active.id} is still active"))
            } else {
                Outcome.Success(insertSession(request, clock.now()))
            }
        }

    override suspend fun pause(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state != STATE_RUNNING) return@writing
            command(row.id, TimerEventKind.PAUSE, clock.now())
            setState(row.id, STATE_PAUSED)
        }

    override suspend fun resume(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state != STATE_PAUSED) return@writing
            command(row.id, TimerEventKind.RESUME, clock.now())
            setState(row.id, STATE_RUNNING)
        }

    override suspend fun finish(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state == STATE_ENDED) return@writing
            end(row.toDomain(), endOf(row.toDomain(), clock.now()), discarded = false)
        }

    override suspend fun startBreak(workId: String, settings: PomodoroSettings): Outcome<Unit> =
        writing {
            val row = sessions.selectById(workId).executeAsOneOrNull() ?: return@writing
            if (row.state == STATE_ENDED || row.kind != TimerKind.POMODORO_WORK.name) return@writing
            val work = row.toDomain()
            val now = clock.now()
            end(work, now, discarded = false)
            val seriesId = work.seriesId ?: work.id
            val breakKind = settings.breakAfter(sessions.countWorkInSeries(seriesId).executeAsOne().toInt())
            insertSession(
                TimerRequest(
                    kind = breakKind,
                    title = work.title,
                    taskId = work.taskId,
                    target = settings.breakLength(breakKind),
                    seriesId = seriesId,
                    cycle = work.cycle,
                ),
                startedAt = now,
            )
        }

    override suspend fun discard(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state == STATE_ENDED) return@writing
            end(row.toDomain(), clock.now(), discarded = true)
        }

    override suspend fun settle(now: Instant): Outcome<Unit> =
        writing {
            val row = sessions.selectActive().executeAsOneOrNull() ?: return@writing
            val session = row.toDomain()
            val reachedAt = session.targetReachedAt() ?: return@writing
            if (reachedAt <= now) end(session, reachedAt, discarded = false)
        }

    override suspend fun workCountInSeries(seriesId: String): Int =
        withContext(dispatchers.io) { sessions.countWorkInSeries(seriesId).executeAsOne().toInt() }

    /** A self-ending timer stops counting at its target, even if the app only notices later. */
    private fun endOf(session: TimerSession, now: Instant): Instant {
        val reachedAt = session.targetReachedAt()
        return if (reachedAt != null && reachedAt < now) reachedAt else now
    }

    private fun insertSession(request: TimerRequest, startedAt: Instant): String {
        val id = ids.newId()
        val at = startedAt.toEpochMilliseconds()
        sessions.insert(
            id = id,
            kind = request.kind.name,
            title = request.title.trim(),
            task_id = request.taskId,
            target_ms = request.target?.inWholeMilliseconds,
            series_id = request.seriesId,
            cycle = request.cycle?.toLong(),
            state = STATE_RUNNING,
            started_at = at,
            device_id = outbox.deviceId(),
            created_at = clock.now().toEpochMilliseconds(),
            updated_at = clock.now().toEpochMilliseconds(),
        )
        command(id, TimerEventKind.START, startedAt)
        recordSession(id)
        return id
    }

    private fun end(session: TimerSession, at: Instant, discarded: Boolean) {
        command(session.id, TimerEventKind.END, at)
        val running = session.elapsedAt(at)
        val outcome =
            when {
                discarded -> OUTCOME_DISCARDED
                session.target == null || running >= session.target -> OUTCOME_COMPLETED
                else -> OUTCOME_PARTIAL
            }
        val activityId =
            if (!discarded && session.kind.logsActivity && running >= MIN_LOGGED) {
                ledger.insert(
                    ActivityDraft(
                        title = session.title.ifBlank { session.kind.defaultTitle() },
                        taskId = session.taskId,
                        startedAt = session.startedAt,
                        endedAt = at,
                        pause = (at - session.startedAt) - running,
                        outcome =
                            if (outcome == OUTCOME_COMPLETED) ActivityOutcome.COMPLETED else ActivityOutcome.PARTIAL,
                    ),
                    source = ActivitySource.TIMER,
                    sessionId = session.id,
                )
            } else {
                null
            }
        sessions.finish(
            endedAt = at.toEpochMilliseconds(),
            outcome = outcome,
            activityId = activityId,
            updatedAt = clock.now().toEpochMilliseconds(),
            id = session.id,
        )
        recordSession(session.id)
    }

    private fun command(sessionId: String, kind: TimerEventKind, at: Instant) {
        val id = ids.newId()
        events.insert(
            id = id,
            session_id = sessionId,
            kind = kind.name,
            at = at.toEpochMilliseconds(),
            device_id = outbox.deviceId(),
            created_at = clock.now().toEpochMilliseconds(),
        )
        val row = events.selectById(id).executeAsOne()
        outbox.record(
            TimerPayloads.TIMER_EVENT,
            row.id,
            1,
            SyncOperation.UPSERT,
            TimerPayloads.event(row),
            TimerPayloads.VERSION,
            TimerPayloads.REALTIME_PRIORITY,
        )
    }

    private fun setState(id: String, state: String) {
        sessions.updateState(state = state, updatedAt = clock.now().toEpochMilliseconds(), id = id)
        recordSession(id)
    }

    private fun recordSession(id: String) {
        val row = sessions.selectById(id).executeAsOne()
        outbox.record(
            TimerPayloads.TIMER_SESSION,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            TimerPayloads.session(row),
            TimerPayloads.VERSION,
            TimerPayloads.REALTIME_PRIORITY,
        )
    }

    private fun Timer_session.toDomain(): TimerSession =
        TimerSession(
            id = id,
            kind = TimerKind.fromStorage(kind),
            title = title,
            taskId = task_id,
            target = target_ms?.milliseconds,
            seriesId = series_id,
            cycle = cycle?.toInt(),
            isPaused = state == STATE_PAUSED,
            startedAt = Instant.fromEpochMilliseconds(started_at),
            events =
                events.selectForSession(id).executeAsList().map {
                    TimerEvent(TimerEventKind.valueOf(it.kind), Instant.fromEpochMilliseconds(it.at))
                },
        )

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)

    private suspend fun <T> writingOutcome(block: () -> Outcome<T>): Outcome<T> =
        when (val result = database.write(dispatchers, block)) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> result
        }

    private companion object {
        const val STATE_RUNNING = "RUNNING"
        const val STATE_PAUSED = "PAUSED"
        const val STATE_ENDED = "ENDED"
        const val OUTCOME_COMPLETED = "COMPLETED"
        const val OUTCOME_PARTIAL = "PARTIAL"
        const val OUTCOME_DISCARDED = "DISCARDED"
    }
}

/** Fallback title for an unnamed session, kept in Italian like the rest of the stored user text. */
internal fun TimerKind.defaultTitle(): String =
    when (this) {
        TimerKind.STOPWATCH -> "Cronometro"
        TimerKind.COUNTDOWN -> "Countdown"
        TimerKind.POMODORO_WORK -> "Pomodoro"
        TimerKind.POMODORO_BREAK -> "Pausa"
        TimerKind.POMODORO_LONG_BREAK -> "Pausa lunga"
    }
