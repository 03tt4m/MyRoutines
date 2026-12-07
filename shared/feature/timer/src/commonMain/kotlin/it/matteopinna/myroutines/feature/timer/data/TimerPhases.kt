package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import it.matteopinna.myroutines.feature.timer.domain.TimerEventKind
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerRequest
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * An automatic next phase starts only if the previous one ended just now. When the app notices
 * much later, nobody was there: starting work by itself would invent time (spec §6 Recovery).
 */
private val AUTO_NEXT_GRACE = 2.minutes

/** Safety stop for chained automatic phases in one settle. */
private const val MAX_CHAINED_PHASES = 3

/** Opening and closing sessions, with their ledger entries and the automatic Pomodoro phases. */
internal class TimerPhases(
    private val rows: TimerRows,
    private val outbox: SyncOutbox,
    private val ledger: LedgerWriter,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    private val sessions = rows.sessions

    fun settle(now: Instant) {
        repeat(MAX_CHAINED_PHASES) {
            val session =
                sessions.selectActive().executeAsOneOrNull()?.let { with(rows) { it.toDomain() } } ?: return
            val reachedAt = session.targetReachedAt() ?: return
            if (reachedAt > now) return
            end(session, reachedAt, discarded = false, automatic = true)
            when {
                session.kind == TimerKind.POMODORO_WORK -> {
                    startBreakAfter(session, reachedAt, automatic = true)
                }

                session.kind.isBreak && session.autoNext && now - reachedAt <= AUTO_NEXT_GRACE -> {
                    startNextWork(session, reachedAt)
                }

                else -> {
                    return
                }
            }
        }
    }

    /** A self-ending timer stops counting at its target, even if the app only notices later. */
    fun endOf(session: TimerSession, requested: Instant): Instant {
        val reachedAt = session.targetReachedAt()
        return if (reachedAt != null && reachedAt < requested) reachedAt else requested
    }

    fun startBreakAfter(work: TimerSession, at: Instant, automatic: Boolean = false) {
        val settings = work.pomodoro
        val seriesId = work.seriesId ?: work.id
        val breakKind = settings.breakAfter(sessions.countWorkInSeries(seriesId).executeAsOne().toInt())
        insert(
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
                sound = work.sound,
            ),
            startedAt = at,
            after = if (automatic) work else null,
        )
    }

    fun startNextWork(pause: TimerSession, at: Instant) {
        val settings = pause.pomodoro
        val seriesId = pause.seriesId ?: return
        insert(
            TimerRequest(
                kind = TimerKind.POMODORO_WORK,
                title = pause.title,
                taskId = pause.taskId,
                target = settings.work,
                seriesId = seriesId,
                cycle = sessions.countWorkInSeries(seriesId).executeAsOne().toInt() + 1,
                presetId = pause.presetId,
                autoEnd = settings.autoStartBreak,
                sound = pause.sound,
            ),
            startedAt = at,
            after = pause,
        )
    }

    /**
     * With [after], this is the automatic next phase of that session: its id, times and device come from it,
     * so another device doing the same transition writes the same rows and sync merges them (ADR 0009).
     */
    fun insert(request: TimerRequest, startedAt: Instant, after: TimerSession? = null): String {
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
            plan = request.plan?.encode(),
            sound_profile = request.sound.name,
        )
        val automaticFor =
            if (after !=
                null
            ) {
                sessions.selectById(id).executeAsOne().let { with(rows) { it.toDomain() } }
            } else {
                null
            }
        rows.command(id, TimerEventKind.START, startedAt, automaticFor)
        rows.recordSession(id)
        return id
    }

    /** Writes the END event and, for productive time, the ledger entry. Returns the entry id. */
    fun end(session: TimerSession, at: Instant, discarded: Boolean, automatic: Boolean = false): String? {
        rows.command(session.id, TimerEventKind.END, at, automaticFor = if (automatic) session else null)
        rows.closeInterruption(session.id, at)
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
        rows.recordSession(session.id)
        return activityId
    }

    fun outcomeOf(target: Duration?, running: Duration, discarded: Boolean): String =
        when {
            discarded -> OUTCOME_DISCARDED
            target == null || running >= target -> OUTCOME_COMPLETED
            else -> OUTCOME_PARTIAL
        }
}
