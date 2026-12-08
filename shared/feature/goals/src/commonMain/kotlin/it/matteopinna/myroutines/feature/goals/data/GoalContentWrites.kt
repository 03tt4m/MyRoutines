package it.matteopinna.myroutines.feature.goals.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** The links, milestones and manual entries of a goal. */
internal class GoalContentWrites(
    private val database: MyRoutinesDatabase,
    private val sync: GoalSync,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) {
    private val links = database.goalLinkQueries
    private val milestones = database.goalMilestoneQueries
    private val entries = database.goalEntryQueries

    suspend fun addLink(goalId: String, type: LinkType, targetId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            val existing = links.selectExisting(goalId, type.name, targetId).executeAsOneOrNull()
            when {
                existing == null -> {
                    val id = ids.newId()
                    links.insert(id, goalId, type.name, targetId, now, now)
                    sync.link(id)
                }

                existing.deleted_at != null -> {
                    links.restore(now, existing.id)
                    sync.link(existing.id)
                }

                else -> {
                    Unit
                }
            }
        }

    suspend fun removeLink(linkId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            links.setDeleted(now, now, linkId)
            sync.link(linkId)
        }

    suspend fun addMilestone(
        goalId: String,
        title: String,
        threshold: Double?,
        dueDate: LocalDate?,
        afterId: String?,
    ): Outcome<String> {
        if (title.isBlank()) {
            return Outcome.Failure(
                AppError.Validation("title", "A milestone needs a title", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        if (threshold != null && threshold <= 0) {
            return Outcome.Failure(
                AppError.Validation(
                    "threshold",
                    "The threshold must be positive",
                    AppError.Validation.Reason.OUT_OF_RANGE,
                ),
            )
        }
        return database.write(dispatchers) {
            val id = ids.newId()
            val now = now()
            val position = milestones.maxPosition(goalId).executeAsOne() + 1
            val due = dueDate?.toString()
            milestones.insert(id, goalId, title.trim(), threshold, due, position, now, now, afterId)
            sync.milestone(id)
            id
        }
    }

    suspend fun setMilestoneReached(milestoneId: String, reached: Boolean): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            milestones.setReached(if (reached) now else null, now, milestoneId)
            sync.milestone(milestoneId)
        }

    suspend fun deleteMilestone(milestoneId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            milestones.setDeleted(now, now, milestoneId)
            sync.milestone(milestoneId)
        }

    suspend fun restoreMilestone(milestoneId: String): Outcome<Unit> =
        database.write(dispatchers) {
            milestones.restore(now(), milestoneId)
            sync.milestone(milestoneId)
        }

    private suspend fun isRules(goalId: String): Boolean =
        withContext(dispatchers.io) {
            database.goalQueries
                .selectById(goalId)
                .executeAsOneOrNull()
                ?.kind == GoalKind.RULES.name
        }

    suspend fun addEntry(
        goalId: String,
        day: LocalDate,
        amount: Double,
        note: String,
    ): Outcome<String> {
        // A zero entry is one time without minutes, which only conditions count.
        val oneTime = amount == 0.0 && isRules(goalId)
        if ((amount == 0.0 && !oneTime) || amount.isNaN()) {
            return Outcome.Failure(
                AppError.Validation("amount", "Nothing to add", AppError.Validation.Reason.MISSING_TEXT),
            )
        }
        return database.write(dispatchers) {
            val id = ids.newId()
            val now = now()
            entries.insert(id, goalId, day.toString(), amount, note.trim(), now, now)
            sync.entry(id)
            id
        }
    }

    suspend fun deleteEntry(entryId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            entries.setDeleted(now, now, entryId)
            sync.entry(entryId)
        }

    suspend fun restoreEntry(entryId: String): Outcome<Unit> =
        database.write(dispatchers) {
            entries.restore(now(), entryId)
            sync.entry(entryId)
        }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
