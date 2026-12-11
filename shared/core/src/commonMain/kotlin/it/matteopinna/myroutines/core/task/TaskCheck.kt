package it.matteopinna.myroutines.core.task

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow

/** Ticking a task off from outside its pages (Planner, Calendar). Implemented by `feature/tasks` (ADR 0002). */
interface TaskCheck {
    fun observeDone(): Flow<Set<String>>

    /** False, with nothing changed, when completing it needs the questions only the task page asks. */
    suspend fun complete(taskId: String): Outcome<Boolean>

    suspend fun reopen(taskId: String): Outcome<Unit>
}
