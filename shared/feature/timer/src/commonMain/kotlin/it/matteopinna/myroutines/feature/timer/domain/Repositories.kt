package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** One primary timer at a time (spec §6): starting another while one is active fails with a Conflict. */
interface TimerRepository {
    fun observeActive(): Flow<TimerSession?>

    fun observeLastEnded(): Flow<EndedSession?>

    suspend fun start(request: TimerRequest): Outcome<String>

    suspend fun pause(id: String): Outcome<Unit>

    suspend fun resume(id: String): Outcome<Unit>

    /** Ends the session now; productive kinds are written to the Activity Ledger in the same transaction. */
    suspend fun finish(id: String): Outcome<Unit>

    /** Ends a Pomodoro work session and starts its break, atomically. */
    suspend fun startBreak(workId: String, settings: PomodoroSettings): Outcome<Unit>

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
}

interface TaskOptions {
    fun observeOpen(): Flow<List<TaskOption>>
}
