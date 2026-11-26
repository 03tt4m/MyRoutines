package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface RoutineRepository {
    fun observeAll(): Flow<List<Routine>>

    fun observe(id: String): Flow<Routine?>

    /** Creates the routine when its id is blank. Returns the id. */
    suspend fun save(routine: Routine): Outcome<String>

    suspend fun delete(id: String): Outcome<Unit>
}

interface RunRepository {
    fun observeActive(): Flow<List<RoutineRun>>

    fun observe(id: String): Flow<RoutineRun?>

    /** Runs from [since] on, newest first, without steps. */
    fun observeSince(since: LocalDate): Flow<List<RoutineRun>>

    /** Fails with a conflict if the routine already has a run in progress. */
    suspend fun start(routineId: String, variant: Variant): Outcome<String>

    suspend fun setStep(runId: String, stepId: String, state: StepState): Outcome<Unit>

    /** Adds a step to this run only; the template stays as it is. */
    suspend fun addStep(runId: String, title: String): Outcome<Unit>

    suspend fun pause(runId: String): Outcome<Unit>

    suspend fun resume(runId: String): Outcome<Unit>

    /** Ends the run and writes it in the Activity Ledger. Returns the final state. */
    suspend fun finish(runId: String, notes: String): Outcome<RunState>

    suspend fun abandon(runId: String): Outcome<Unit>

    /** Marks today's planned occurrence as skipped, so it does not break the streak. */
    suspend fun skipToday(routineId: String): Outcome<Unit>
}
