package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** One primary timer at a time (spec §6): starting another while one is active fails with a Conflict. */
interface TimerRepository {
    fun observeActive(): Flow<TimerSession?>

    /**
     * Sessions still open besides the active one: only after offline starts on two devices (ADR 0009).
     * They are not ended by themselves; the user stops them at the last command, now, or discards them.
     */
    fun observeOthers(): Flow<List<TimerSession>>

    fun observeLastEnded(): Flow<EndedSession?>

    suspend fun start(request: TimerRequest): Outcome<String>

    suspend fun pause(id: String): Outcome<Unit>

    suspend fun resume(id: String): Outcome<Unit>

    /**
     * Ends the session now; productive kinds are written to the Activity Ledger in the same transaction.
     * Returns the ledger entry id, or null when nothing was logged.
     */
    suspend fun finish(id: String): Outcome<String?>

    /**
     * Ends a forgotten session at [at], an instant the user picked between its last command and now.
     * The END event keeps its creation time, so the late correction stays visible.
     */
    suspend fun finishAt(id: String, at: Instant): Outcome<String?>

    /** Ends a Pomodoro work session and starts the break of its preset, atomically. Returns the ledger id. */
    suspend fun startBreak(workId: String): Outcome<String?>

    /** Explains the current pause: what interrupted the session. */
    suspend fun markInterruption(id: String, category: InterruptionCategory, reason: String?): Outcome<Unit>

    suspend fun updateNotes(id: String, notes: String): Outcome<Unit>

    /** Makes this device the one that sounds the alerts of the session. */
    suspend fun claimRinger(id: String): Outcome<Unit>

    /** Records that an alert sounded at [at], so the other devices drop that moment. Also on an ended session. */
    suspend fun markAlerted(id: String, at: Instant): Outcome<Unit>

    /** Whether the alert of session [id] due at [at] still has to sound here (see [alertStillDue]). */
    suspend fun isAlertDue(id: String, at: Instant): Boolean

    /** Throws the session away: nothing goes to the ledger. */
    suspend fun discard(id: String): Outcome<Unit>

    /** Ends self-ending timers whose target was reached before [now], at the exact instant it was reached. */
    suspend fun settle(now: Instant): Outcome<Unit>

    suspend fun workCountInSeries(seriesId: String): Int
}

interface ActivityRepository {
    fun observeBetween(from: Instant, to: Instant): Flow<List<Activity>>

    suspend fun add(draft: ActivityDraft): Outcome<String>

    /** Changes to times or outcome keep the previous values in the correction history. */
    suspend fun correct(id: String, draft: ActivityDraft, reason: String?): Outcome<Unit>

    suspend fun delete(id: String): Outcome<Unit>

    suspend fun restore(id: String): Outcome<Unit>

    fun observe(id: String): Flow<Activity?>

    /** Sets the outcome and notes right after a session. Not a correction: nothing was recorded before. */
    suspend fun annotate(id: String, outcome: ActivityOutcome, notes: String): Outcome<Unit>
}

interface PresetRepository {
    /** Presets in display order; the built-in ones are created the first time. */
    fun observeAll(): Flow<List<TimerPreset>>

    suspend fun get(id: String?): TimerPreset

    /** Inserts a new preset (blank id) or updates an existing one. Returns its id. */
    suspend fun save(preset: TimerPreset): Outcome<String>

    suspend fun delete(id: String): Outcome<Unit>
}

interface TaskOptions {
    fun observeOpen(): Flow<List<TaskOption>>
}
