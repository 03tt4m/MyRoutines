package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.timer.domain.EndedSession
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.TimerEventKind
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import it.matteopinna.myroutines.feature.timer.domain.alertStillDue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlTimerRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    ledger: LedgerWriter,
    presets: PresetLookup,
    ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : TimerRepository {
    private val rows = TimerRows(database, outbox, presets, ids, clock)
    private val phases = TimerPhases(rows, outbox, ledger, ids, clock)
    private val repair = TimerSessionRepair(database, rows, ledger, phases)
    private val sessions = rows.sessions

    // Every command also updates its session row, so watching timer_session is enough to see new events.
    override fun observeActive(): Flow<TimerSession?> =
        sessions
            .selectActive()
            .asFlow()
            .map { query -> query.executeAsOneOrNull()?.let { with(rows) { it.toDomain() } } }
            .flowOn(dispatchers.io)

    override fun observeOthers(): Flow<List<TimerSession>> =
        sessions
            .selectAllActive()
            .asFlow()
            .map { query -> query.executeAsList().drop(1).map { with(rows) { it.toDomain() } } }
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
                Outcome.Success(phases.insert(request, clock.now()))
            }
        }

    override suspend fun pause(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state != STATE_RUNNING) return@writing
            rows.command(row.id, TimerEventKind.PAUSE, clock.now())
            rows.setState(row.id, STATE_PAUSED)
        }

    override suspend fun resume(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state != STATE_PAUSED) return@writing
            val now = clock.now()
            rows.command(row.id, TimerEventKind.RESUME, now)
            rows.closeInterruption(row.id, now)
            rows.setState(row.id, STATE_RUNNING)
        }

    override suspend fun finish(id: String): Outcome<String?> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing null
            if (row.state == STATE_ENDED) return@writing null
            val session = with(rows) { row.toDomain() }
            phases.end(session, phases.endOf(session, clock.now()), discarded = false)
        }

    override suspend fun finishAt(id: String, at: Instant): Outcome<String?> =
        writingOutcome {
            val row = sessions.selectById(id).executeAsOneOrNull()
            if (row == null || row.state == STATE_ENDED) return@writingOutcome Outcome.Success(null)
            val session = with(rows) { row.toDomain() }
            if (at < session.lastEventAt || at > clock.now()) {
                Outcome.Failure(
                    AppError.Validation(
                        "at",
                        "End must be between the last command and now",
                        AppError.Validation.Reason.END_BEFORE_START,
                    ),
                )
            } else {
                Outcome.Success(phases.end(session, phases.endOf(session, at), discarded = false))
            }
        }

    override suspend fun startBreak(workId: String): Outcome<String?> =
        writing {
            val row = sessions.selectById(workId).executeAsOneOrNull() ?: return@writing null
            if (row.state == STATE_ENDED || row.kind != TimerKind.POMODORO_WORK.name) return@writing null
            val now = clock.now()
            val work = with(rows) { row.toDomain() }
            val activityId = phases.end(work, now, discarded = false)
            phases.startBreakAfter(work, now)
            activityId
        }

    override suspend fun discard(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state == STATE_ENDED) return@writing
            phases.end(with(rows) { row.toDomain() }, clock.now(), discarded = true)
        }

    override suspend fun claimRinger(id: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state == STATE_ENDED || row.ringer_device_id == outbox.deviceId()) return@writing
            sessions.setRinger(outbox.deviceId(), clock.now().toEpochMilliseconds(), id)
            rows.recordSession(id)
        }

    override suspend fun markAlerted(id: String, at: Instant): Outcome<Unit> =
        writing {
            // An ended session too: a timer that ends by itself is already closed when its alert sounds (E-A8-3).
            sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            sessions.markAlerted(at.toEpochMilliseconds(), clock.now().toEpochMilliseconds(), id)
            rows.recordSession(id)
        }

    override suspend fun isAlertDue(id: String, at: Instant): Boolean =
        withContext(dispatchers.io) {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@withContext true
            alertStillDue(
                row.ended_at?.let(Instant::fromEpochMilliseconds),
                row.alerted_at?.let(Instant::fromEpochMilliseconds),
                at,
            )
        }

    override suspend fun settle(now: Instant): Outcome<Unit> = writing { phases.settle(now) }

    override suspend fun markInterruption(id: String, category: InterruptionCategory, reason: String?): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.state != STATE_PAUSED) return@writing
            rows.interrupt(row, category, reason)
        }

    override suspend fun updateNotes(id: String, notes: String): Outcome<Unit> =
        writing {
            val row = sessions.selectById(id).executeAsOneOrNull() ?: return@writing
            if (row.notes == notes) return@writing
            sessions.updateNotes(notes = notes, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            rows.recordSession(id)
        }

    override suspend fun workCountInSeries(seriesId: String): Int =
        withContext(dispatchers.io) { sessions.countWorkInSeries(seriesId).executeAsOne().toInt() }

    /** See [TimerSessionRepair.reconcile]; call it inside the sync transaction. */
    internal fun reconcile(sessionId: String) = repair.reconcile(sessionId)

    private suspend fun <T> writing(block: () -> T): Outcome<T> = database.write(dispatchers, block)

    private suspend fun <T> writingOutcome(block: () -> Outcome<T>): Outcome<T> =
        when (val result = database.write(dispatchers, block)) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> result
        }
}
