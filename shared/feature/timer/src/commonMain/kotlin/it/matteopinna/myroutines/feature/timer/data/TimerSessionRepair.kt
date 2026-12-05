package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Timer_session
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import it.matteopinna.myroutines.feature.timer.domain.TimerMath
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import kotlin.time.Instant

/** Brings sessions in line with their commands after sync (ADR 0009). */
internal class TimerSessionRepair(
    private val database: MyRoutinesDatabase,
    private val rows: TimerRows,
    private val ledger: LedgerWriter,
    private val phases: TimerPhases,
) {
    private val sessions = rows.sessions

    /**
     * Brings a session in line with its commands after sync (ADR 0009). The first END closes it whatever
     * the row says, and its ledger entry follows that end; without an END the commands decide running or
     * paused. Fixes are written one past the row's update time, so devices fixing the same row agree.
     * Call it inside the sync transaction.
     */
    fun reconcile(sessionId: String) {
        val row = sessions.selectById(sessionId).executeAsOneOrNull() ?: return
        val session = with(rows) { row.toDomain() }
        val endAt = TimerMath.endAt(session.events)
        if (endAt == null) followCommands(row, session) else close(row, session, endAt)
    }

    /** Without an END the commands decide running or paused. */
    private fun followCommands(row: Timer_session, session: TimerSession) {
        // Ended, but its END command is still on the way: nothing to undo.
        if (row.state == STATE_ENDED) return
        val state = if (session.isPaused) STATE_PAUSED else STATE_RUNNING
        if (row.state == state) return
        sessions.updateState(state = state, updatedAt = row.updated_at + 1, id = row.id)
        rows.recordSession(row.id)
    }

    /** Closes the session at [endAt] and brings its ledger entry to the same end. */
    private fun close(row: Timer_session, session: TimerSession, endAt: Instant) {
        val discarded = row.state == STATE_ENDED && row.outcome == OUTCOME_DISCARDED
        val running = session.elapsedAt(endAt)
        val outcome = phases.outcomeOf(session.target, running, discarded)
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
        rows.closeInterruption(row.id, endAt)
        sessions.finish(
            endedAt = endAt.toEpochMilliseconds(),
            outcome = outcome,
            activityId = activityId,
            updatedAt = row.updated_at + 1,
            id = row.id,
        )
        rows.recordSession(row.id)
    }

    /** The ledger entry of an ended session, created or brought to [endAt]. Returns its id. */
    fun reconcileEntry(row: Timer_session, session: TimerSession, endAt: Instant, outcome: String): String {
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
}
