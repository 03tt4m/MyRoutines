package it.matteopinna.myroutines.feature.goals.domain

import it.matteopinna.myroutines.core.error.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

interface GoalRepository {
    /** Every goal not deleted, with what it needs to be evaluated. Ledger times become days in [zone]. */
    fun observeAll(zone: TimeZone): Flow<List<GoalData>>

    fun observeLinks(goalId: String): Flow<List<GoalLink>>

    fun observeHistory(goalId: String): Flow<List<GoalEvent>>

    /** Projects, tasks, routines and categories a goal can be linked to. */
    fun observeLinkOptions(): Flow<List<LinkOption>>

    /** Creates the goal; its levels become the original ones. Returns the id. */
    suspend fun create(goal: Goal): Outcome<String>

    /** Title, notes, unit, color, start and deadline. A new deadline is recorded in the history. */
    suspend fun updateDetails(goal: Goal, reason: String = ""): Outcome<Unit>

    /** Changes the current levels; the original ones stay, the change goes to the history. */
    suspend fun resize(goalId: String, levels: Levels, reason: String = ""): Outcome<Unit>

    suspend fun setState(goalId: String, state: GoalState, reason: String = ""): Outcome<Unit>

    suspend fun delete(goalId: String): Outcome<Unit>

    suspend fun restore(goalId: String): Outcome<Unit>

    /** Links the goal; linking something already linked does nothing. */
    suspend fun addLink(goalId: String, type: LinkType, targetId: String): Outcome<Unit>

    suspend fun removeLink(linkId: String): Outcome<Unit>

    suspend fun addMilestone(
        goalId: String,
        title: String,
        threshold: Double?,
        dueDate: LocalDate?,
        afterId: String? = null,
    ): Outcome<String>

    suspend fun setMilestoneReached(milestoneId: String, reached: Boolean): Outcome<Unit>

    suspend fun deleteMilestone(milestoneId: String): Outcome<Unit>

    suspend fun restoreMilestone(milestoneId: String): Outcome<Unit>

    suspend fun addEntry(
        goalId: String,
        day: LocalDate,
        amount: Double,
        note: String,
    ): Outcome<String>

    suspend fun deleteEntry(entryId: String): Outcome<Unit>

    suspend fun restoreEntry(entryId: String): Outcome<Unit>
}

enum class LinkType {
    PROJECT,
    TASK,
    ROUTINE,
    CATEGORY,
    TAG,

    /** Every task and activity whose title contains the word: a rule, not a single item (ADR 0025). */
    KEYWORD,

    /** Every task made from a template (ADR 0037). */
    TEMPLATE,
    ;

    companion object {
        fun fromStorage(value: String): LinkType = entries.firstOrNull { it.name == value } ?: TASK
    }
}

/** [title] is null when the linked item was deleted: the link stays, but feeds nothing new. */
data class GoalLink(
    val id: String,
    val type: LinkType,
    val targetId: String,
    val title: String?,
)

data class LinkOption(
    val type: LinkType,
    val id: String,
    val title: String,
)
