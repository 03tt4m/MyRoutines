package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Timer_session
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import it.matteopinna.myroutines.feature.timer.domain.EndedSession
import it.matteopinna.myroutines.feature.timer.domain.Interruption
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Shorter runs are taps by mistake: they end the timer but do not go to the ledger. */
private val MIN_LOGGED = 1.seconds

/**
 * An automatic next phase starts only if the previous one ended just now. When the app notices
 * much later, nobody was there: starting work by itself would invent time (spec §6 Recovery).
 */
private val AUTO_NEXT_GRACE = 2.minutes

/** Safety stop for chained automatic phases in one settle. */
private const val MAX_CHAINED_PHASES = 3

internal class SqlTimerRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ledger: LedgerWriter,
    private val presets: PresetLookup,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : TimerRepository {
    private val sessions = database.timerSessionQueries
    private val events = database.timerEventQueries
    private val interruptions = database.timerInterruptionQueries

    // Every command also updates its session row, so watching timer_session is enough to see new events.
    override fun observeActive(): Flow<TimerSession?> =
        sessions
            .selectActive()
            .asFlow()
            .map { query -> query.executeAsOneOrNull()?.toDomain() }
            .flowOn(dispatchers.io)

    override fun observeOthers(): Flow<List<TimerSession>> =
        sessions
            .selectAllActive()
            .asFlow()
            .map { query -> query.executeAsList().drop(1).map { it.toDomain() } }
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
                        presetId = row.preset_id,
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
            val now = clock.now()
            command(row.id, TimerEventKind.RESUME, now)
            closeInterruption(row.id, now)
            setState(row.id, STATE_RUNNING)
        }

    override suspend fun finish(id: String): Outcome<String?> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing null
            if (row.state == STATE_ENDED) return@writing null
            val session = row.toDomain()
            end(session, endOf(session, clock.now()), discarded = false)
        }

    override suspend fun finishAt(id: String, at: Instant): Outcome<String?> =
        writingOutcome {
            val row = sessions.selectById(id).executeAsOneOrNull()
            if (row == null || row.state == STATE_ENDED) return@writingOutcome Outcome.Success(null)
            val session = row.toDomain()
            if (at < session.lastEventAt || at > clock.now()) {
                Outcome.Failure(
                    AppError.Validation(
                        "at",
                        "End must be between the last command and now",
                        AppError.Validation.Reason.END_BEFORE_START,
                    ),
                )
            } else {
                Outcome.Success(end(session, endOf(session, at), discarded = false))
            }
        }

    override suspend fun startBreak(workId: String): Outcome<String?> =
        writing {
            val row = sessions.selectById(workId).executeAsOneOrNull() ?: return@writing null
            if (row.state == STATE_ENDED || row.kind != TimerKind.POMODORO_WORK.name) return@writing null
            val now = clock.now()
            val work = row.toDomain()
            val activityId = end(work, now, discarded = false)
            startBreakAfter(work, now)
            activityId
        }

    override suspend fun discard(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state == STATE_ENDED) return@writing
            end(row.toDomain(), clock.now(), discarded = true)
        }

    override suspend fun settle(now: Instant): Outcome<Unit> =
        writing {
            repeat(MAX_CHAINED_PHASES) {
                val session = sessions.selectActive().executeAsOneOrNull()?.toDomain() ?: return@writing
                val reachedAt = session.targetReachedAt() ?: return@writing
                if (reachedAt > now) return@writing
                end(session, reachedAt, discarded = false, automatic = true)
                when {
                    session.kind == TimerKind.POMODORO_WORK -> {
                        startBreakAfter(session, reachedAt, automatic = true)
                    }

                    session.kind.isBreak && session.autoNext && now - reachedAt <= AUTO_NEXT_GRACE -> {
                        startNextWork(session, reachedAt)
                    }

                    else -> {
                        return@writing
                    }
                }
            }
        }

    override suspend fun markInterruption(id: String, category: InterruptionCategory, reason: String?): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state != STATE_PAUSED) return@writing
            val session = row.toDomain()
            val open = session.openInterruption
            val cleanReason = reason?.trim()?.ifBlank { null }
            val interruptionId =
                if (open != null) {
                    interruptions.setCategory(category = category.name, reason = cleanReason, id = open.id)
                    open.id
                } else {
                    val newId = ids.newId()
                    interruptions.insert(
                        id = newId,
                        session_id = id,
                        category = category.name,
                        reason = cleanReason,
                        started_at = (session.pausedSince ?: clock.now()).toEpochMilliseconds(),
                        device_id = outbox.deviceId(),
                        created_at = clock.now().toEpochMilliseconds(),
                    )
                    newId
                }
            recordInterruption(interruptionId)
            setState(id, row.state)
        }

    override suspend fun updateNotes(id: String, notes: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.notes == notes) return@writing
            sessions.updateNotes(notes = notes, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            recordSession(id)
        }

    override suspend fun workCountInSeries(seriesId: String): Int =
        withContext(dispatchers.io) { sessions.countWorkInSeries(seriesId).executeAsOne().toInt() }

    /** A self-ending timer stops counting at its target, even if the app only notices later. */
    private fun endOf(session: TimerSession, requested: Instant): Instant {
        val reachedAt = session.targetReachedAt()
        return if (reachedAt != null && reachedAt < requested) reachedAt else requested
    }

    private fun startBreakAfter(work: TimerSession, at: Instant, automatic: Boolean = false) {
        val settings = work.pomodoro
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
                presetId = work.presetId,
                autoEnd = true,
                autoNext = settings.autoStartWork,
            ),
            startedAt = at,
            after = if (automatic) work else null,
        )
    }

    private fun startNextWork(pause: TimerSession, at: Instant) {
        val settings = pause.pomodoro
        val seriesId = pause.seriesId ?: return
        insertSession(
            TimerRequest(
                kind = TimerKind.POMODORO_WORK,
                title = pause.title,
                taskId = pause.taskId,
                target = settings.work,
                seriesId = seriesId,
                cycle = sessions.countWorkInSeries(seriesId).executeAsOne().toInt() + 1,
                presetId = pause.presetId,
                autoEnd = settings.autoStartBreak,
            ),
            startedAt = at,
            after = pause,
        )
    }

    /**
     * With [after], this is the automatic next phase of that session: its id, times and device come from it,
     * so another device doing the same transition writes the same rows and sync merges them (ADR 0009).
     */
    private fun insertSession(request: TimerRequest, startedAt: Instant, after: TimerSession? = null): String {
        val id = after?.let { UuidV7Generator.derived(startedAt.toEpochMilliseconds(), "${it.id}|next") } ?: ids.newId()
        if (after != null && sessions.selectById(id).executeAsOneOrNull() != null) return id
        val now = if (after != null) startedAt.toEpochMilliseconds() else clock.now().toEpochMilliseconds()
        sessions.insert(
            id = id,
            kind = request.kind.name,
            title = request.title.trim(),
            task_id = request.taskId,
            target_ms = request.target?.inWholeMilliseconds,
            series_id = request.seriesId,
            cycle = request.cycle?.toLong(),
            state = STATE_RUNNING,
            started_at = startedAt.toEpochMilliseconds(),
            device_id = after?.deviceId?.ifBlank { null } ?: outbox.deviceId(),
            created_at = now,
            updated_at = now,
            preset_id = request.presetId,
            auto_end = if (request.autoEnd) 1L else 0L,
            auto_next = if (request.autoNext) 1L else 0L,
        )
        val automaticFor = if (after != null) sessions.selectById(id).executeAsOne().toDomain() else null
        command(id, TimerEventKind.START, startedAt, automaticFor)
        recordSession(id)
        return id
    }

    /** Writes the END event and, for productive time, the ledger entry. Returns the entry id. */
    private fun end(session: TimerSession, at: Instant, discarded: Boolean, automatic: Boolean = false): String? {
        command(session.id, TimerEventKind.END, at, automaticFor = if (automatic) session else null)
        closeInterruption(session.id, at)
        val running = session.elapsedAt(at)
        val target = session.target
        val outcome = outcomeOf(target, running, discarded)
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
                        notes = session.notes,
                    ),
                    source = ActivitySource.TIMER,
                    sessionId = session.id,
                    interruptions = session.interruptions.size,
                    // The session id: two devices ending the same session write one entry (ADR 0009).
                    id = session.id,
                    deviceId = if (automatic) session.deviceId.ifBlank { null } else null,
                    createdAt = if (automatic) at else null,
                )
            } else {
                null
            }
        sessions.finish(
            endedAt = at.toEpochMilliseconds(),
            outcome = outcome,
            activityId = activityId,
            updatedAt = if (automatic) at.toEpochMilliseconds() else clock.now().toEpochMilliseconds(),
            id = session.id,
        )
        recordSession(session.id)
        return activityId
    }

    /**
     * Brings a session in line with its commands after sync (ADR 0009). The first END closes it whatever
     * the row says, and its ledger entry follows that end; without an END the commands decide running or
     * paused. Fixes are written one past the row's update time, so devices fixing the same row agree.
     * Call it inside the sync transaction.
     */
    internal fun reconcile(sessionId: String) {
        val row = sessions.selectById(sessionId).executeAsOneOrNull() ?: return
        val session = row.toDomain()
        val endAt = TimerMath.endAt(session.events)
        if (endAt == null) {
            // Ended, but its END command is still on the way: nothing to undo.
            if (row.state == STATE_ENDED) return
            val state = if (session.isPaused) STATE_PAUSED else STATE_RUNNING
            if (row.state == state) return
            sessions.updateState(state = state, updatedAt = row.updated_at + 1, id = row.id)
            recordSession(row.id)
            return
        }
        val discarded = row.state == STATE_ENDED && row.outcome == OUTCOME_DISCARDED
        val running = session.elapsedAt(endAt)
        val outcome = outcomeOf(session.target, running, discarded)
        val activityId =
            if (!discarded && session.kind.logsActivity && running >= MIN_LOGGED) {
                reconcileEntry(row, session, endAt, outcome)
            } else {
                row.activity_id
            }
        val unchanged =
            row.state == STATE_ENDED && row.ended_at == endAt.toEpochMilliseconds() && row.outcome == outcome &&
                row.activity_id == activityId
        if (unchanged) return
        closeInterruption(row.id, endAt)
        sessions.finish(
            endedAt = endAt.toEpochMilliseconds(),
            outcome = outcome,
            activityId = activityId,
            updatedAt = row.updated_at + 1,
            id = row.id,
        )
        recordSession(row.id)
    }

    /** The ledger entry of an ended session, created or brought to [endAt]. Returns its id. */
    private fun reconcileEntry(row: Timer_session, session: TimerSession, endAt: Instant, outcome: String): String {
        val running = session.elapsedAt(endAt)
        val pause = (endAt - session.startedAt) - running
        val activityOutcome = if (outcome == OUTCOME_COMPLETED) ActivityOutcome.COMPLETED else ActivityOutcome.PARTIAL
        val id = row.activity_id ?: session.id
        if (database.activityEntryQueries.selectById(id).executeAsOneOrNull() != null) {
            ledger.refresh(id, endAt, running, pause, activityOutcome)
            return id
        }
        return ledger.insert(
            ActivityDraft(
                title = session.title.ifBlank { session.kind.defaultTitle() },
                taskId = session.taskId,
                startedAt = session.startedAt,
                endedAt = endAt,
                pause = pause,
                outcome = activityOutcome,
                notes = session.notes,
            ),
            source = ActivitySource.TIMER,
            sessionId = session.id,
            interruptions = session.interruptions.size,
            id = session.id,
            deviceId = row.device_id,
            createdAt = endAt,
        )
    }

    private fun outcomeOf(target: Duration?, running: Duration, discarded: Boolean): String =
        when {
            discarded -> OUTCOME_DISCARDED
            target == null || running >= target -> OUTCOME_COMPLETED
            else -> OUTCOME_PARTIAL
        }

    private fun closeInterruption(sessionId: String, at: Instant) {
        val open = interruptions.selectForSession(sessionId).executeAsList().filter { it.ended_at == null }
        if (open.isEmpty()) return
        interruptions.closeOpen(endedAt = at.toEpochMilliseconds(), sessionId = sessionId)
        open.forEach { recordInterruption(it.id) }
    }

    /**
     * Records a command. [automaticFor] marks one the app gives by itself at a target: its id, device and
     * creation time come from that session, so every device that gives it records the same row (ADR 0009).
     */
    private fun command(sessionId: String, kind: TimerEventKind, at: Instant, automaticFor: TimerSession? = null) {
        val id =
            automaticFor?.let { UuidV7Generator.derived(at.toEpochMilliseconds(), "${it.id}|${kind.name}") }
                ?: ids.newId()
        events.insert(
            id = id,
            session_id = sessionId,
            kind = kind.name,
            at = at.toEpochMilliseconds(),
            device_id = automaticFor?.deviceId?.ifBlank { null } ?: outbox.deviceId(),
            created_at = if (automaticFor != null) at.toEpochMilliseconds() else clock.now().toEpochMilliseconds(),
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

    // An interruption changes after it is created (category, end): the version is the update time.
    private fun recordInterruption(id: String) {
        val row = interruptions.selectById(id).executeAsOne()
        outbox.record(
            TimerPayloads.TIMER_INTERRUPTION,
            row.id,
            clock.now().toEpochMilliseconds(),
            SyncOperation.UPSERT,
            TimerPayloads.interruption(row),
            TimerPayloads.VERSION,
            TimerPayloads.REALTIME_PRIORITY,
        )
    }

    private fun Timer_session.toDomain(): TimerSession {
        val commands =
            events.selectForSession(id).executeAsList().map {
                TimerEvent(TimerEventKind.valueOf(it.kind), Instant.fromEpochMilliseconds(it.at))
            }
        return TimerSession(
            id = id,
            kind = TimerKind.fromStorage(kind),
            title = title,
            taskId = task_id,
            target = target_ms?.milliseconds,
            seriesId = series_id,
            cycle = cycle?.toInt(),
            // From the commands, not the row: a row from another device may lag behind them (ADR 0009).
            isPaused = TimerMath.isPaused(commands),
            startedAt = Instant.fromEpochMilliseconds(started_at),
            events = commands,
            autoEnd = auto_end != 0L,
            autoNext = auto_next != 0L,
            presetId = preset_id,
            pomodoro = presets.settingsFor(preset_id),
            notes = notes,
            interruptions =
                interruptions.selectForSession(id).executeAsList().map {
                    Interruption(
                        id = it.id,
                        category =
                            InterruptionCategory.entries.firstOrNull { c -> c.name == it.category }
                                ?: InterruptionCategory.OTHER,
                        reason = it.reason,
                        startedAt = Instant.fromEpochMilliseconds(it.started_at),
                        endedAt = it.ended_at?.let(Instant::fromEpochMilliseconds),
                    )
                },
            deviceId = device_id,
        )
    }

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

/** Synchronous preset lookup for use inside transactions. */
internal fun interface PresetLookup {
    fun settingsFor(presetId: String?): PomodoroSettings
}
