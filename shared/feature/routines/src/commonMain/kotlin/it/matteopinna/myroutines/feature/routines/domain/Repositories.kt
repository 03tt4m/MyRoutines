package it.matteopinna.myroutines.feature.routines.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface RoutineRepository {
    fun observeAll(): Flow<List<Routine>>

    fun observe(id: String): Flow<Routine?>

    /** Creates the routine when its id is blank. Returns the id. */
    suspend fun save(routine: Routine): Outcome<String>

    /** An independent copy named [title], with the same steps and settings. Returns the new id. */
    suspend fun duplicate(id: String, title: String): Outcome<String>

    /** A copy named [title] that keeps following the steps of [id] (ADR 0022). Returns the new id. */
    suspend fun createLinkedCopy(id: String, title: String): Outcome<String>

    suspend fun delete(id: String): Outcome<Unit>

    /** Brings a deleted routine back from the Trash. */
    suspend fun restore(id: String): Outcome<Unit>
}

interface RunRepository {
    fun observeActive(): Flow<List<RoutineRun>>

    fun observe(id: String): Flow<RoutineRun?>

    /** Runs from [since] on, newest first, without steps. */
    fun observeSince(since: LocalDate): Flow<List<RoutineRun>>

    /** The last [limit] runs of one routine, newest first, with their steps (spec §4 Instance/history). */
    fun observeHistory(routineId: String, limit: Long): Flow<List<RoutineRun>>

    /** Fails with a conflict if the routine already has a run in progress. */
    suspend fun start(routineId: String, variant: Variant): Outcome<String>

    suspend fun setStep(runId: String, stepId: String, state: StepState): Outcome<Unit>

    /** Switches the run to [variant]: steps already done or skipped stay, the others follow the variant. */
    suspend fun changeVariant(runId: String, variant: Variant): Outcome<Unit>

    /** Brings the steps not done yet in line with the current template (spec §4 Reference/copy). */
    suspend fun applyTemplate(runId: String): Outcome<Unit>

    /** Keeps the run as it is after a template change, so the app stops proposing the update. */
    suspend fun keepVersion(runId: String): Outcome<Unit>

    suspend fun pause(runId: String): Outcome<Unit>

    suspend fun resume(runId: String): Outcome<Unit>

    /** Ends the run and writes it in the Activity Ledger. Returns the final state. */
    suspend fun finish(
        runId: String,
        notes: String,
        declaration: RunDeclaration = RunDeclaration(),
    ): Outcome<RunState>

    suspend fun abandon(runId: String): Outcome<Unit>

    /** Marks today's planned occurrence as skipped, so it does not break the streak. */
    suspend fun skipToday(routineId: String): Outcome<Unit>

    /** Records the routine as done on [day], today or in the past, with every step done. Returns the run id. */
    suspend fun recordDone(routineId: String, day: LocalDate): Outcome<String>

    /** Takes back today's completions, as when the tick of a quick routine is removed. */
    suspend fun undoToday(routineId: String): Outcome<Unit>

    /** Corrects a step of a closed run; the outcome follows the mandatory steps. */
    suspend fun correctStep(runId: String, stepId: String, done: Boolean): Outcome<Unit>

    /** Corrects the outcome of a closed run: completed, partial or skipped. */
    suspend fun correctOutcome(runId: String, state: RunState): Outcome<Unit>

    /** Deletes a closed run and its entry in the Activity Ledger. */
    suspend fun deleteRun(runId: String): Outcome<Unit>
}
