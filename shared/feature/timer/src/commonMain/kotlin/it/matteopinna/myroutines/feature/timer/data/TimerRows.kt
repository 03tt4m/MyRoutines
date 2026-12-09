package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Timer_session
import it.matteopinna.myroutines.feature.timer.domain.Interruption
import it.matteopinna.myroutines.feature.timer.domain.InterruptionCategory
import it.matteopinna.myroutines.feature.timer.domain.IntervalPlan
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerEvent
import it.matteopinna.myroutines.feature.timer.domain.TimerEventKind
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerMath
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Sessions, commands and interruptions as rows, each change queued for sync inside the caller's transaction. */
internal class TimerRows(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val presets: PresetLookup,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    val sessions = database.timerSessionQueries
    private val events = database.timerEventQueries
    private val interruptions = database.timerInterruptionQueries

    fun Timer_session.toDomain(): TimerSession {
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
            plan = IntervalPlan.decode(plan),
            sound = SoundProfile.fromStorage(sound_profile),
            ringerDeviceId = ringer_device_id,
        )
    }

    /**
     * Records a command. [automaticFor] marks one the app gives by itself at a target: its id, device and
     * creation time come from that session, so every device that gives it records the same row (ADR 0009).
     */
    fun command(sessionId: String, kind: TimerEventKind, at: Instant, automaticFor: TimerSession? = null) {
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

    fun setState(id: String, state: String) {
        sessions.updateState(state = state, updatedAt = clock.now().toEpochMilliseconds(), id = id)
        recordSession(id)
    }

    /** Names the reason of the open pause, opening its interruption when there is none yet. */
    fun interrupt(row: Timer_session, category: InterruptionCategory, reason: String?) {
        val id = row.id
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

    fun closeInterruption(sessionId: String, at: Instant) {
        val open = interruptions.selectForSession(sessionId).executeAsList().filter { it.ended_at == null }
        if (open.isEmpty()) return
        interruptions.closeOpen(endedAt = at.toEpochMilliseconds(), sessionId = sessionId)
        open.forEach { recordInterruption(it.id) }
    }

    fun recordSession(id: String) {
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

    fun recordInterruption(id: String) {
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
}
