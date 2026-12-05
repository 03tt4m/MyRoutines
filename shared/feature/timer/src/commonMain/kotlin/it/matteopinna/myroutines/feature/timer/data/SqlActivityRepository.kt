package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityDraft
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivityRepository
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock
import kotlin.time.Instant

internal class SqlActivityRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ledger: LedgerWriter,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ActivityRepository {
    private val entries = database.activityEntryQueries
    private val attributions = database.activityAttributionQueries
    private val history = CorrectionHistory(database, outbox, ids)

    override fun observeBetween(from: Instant, to: Instant): Flow<List<Activity>> =
        combine(
            entries
                .selectBetween(from.toEpochMilliseconds(), to.toEpochMilliseconds())
                .asFlow()
                .mapToList(dispatchers.io),
            attributions
                .selectBetween(from.toEpochMilliseconds(), to.toEpochMilliseconds())
                .asFlow()
                .mapToList(dispatchers.io),
        ) { rows, links ->
            val byEntry = links.groupBy { it.activity_id }
            rows.map { it.toDomain(byEntry[it.id].orEmpty()) }
        }

    override suspend fun add(draft: ActivityDraft): Outcome<String> {
        draft.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) { ledger.insert(draft, ActivitySource.MANUAL, sessionId = null) }
    }

    override suspend fun correct(id: String, draft: ActivityDraft, reason: String?): Outcome<Unit> {
        draft.validate()?.let { return Outcome.Failure(it) }
        return when (
            val result =
                database.write(dispatchers) {
                    val current = entries.selectById(id).executeAsOneOrNull() ?: return@write false
                    val now = clock.now().toEpochMilliseconds()
                    val timesChanged =
                        current.started_at != draft.startedAt.toEpochMilliseconds() ||
                            current.ended_at != draft.endedAt.toEpochMilliseconds() ||
                            current.duration_ms != draft.duration.inWholeMilliseconds ||
                            current.outcome != draft.outcome.name
                    if (timesChanged) history.record(current, draft, reason, now)
                    entries.update(
                        title = draft.title.trim(),
                        taskId = draft.taskId,
                        startedAt = draft.startedAt.toEpochMilliseconds(),
                        endedAt = draft.endedAt.toEpochMilliseconds(),
                        durationMs = draft.duration.inWholeMilliseconds,
                        pauseMs = draft.pause.inWholeMilliseconds,
                        outcome = draft.outcome.name,
                        notes = draft.notes,
                        updatedAt = now,
                        id = id,
                    )
                    ledger.rewriteExtras(id, draft)
                    ledger.recordActivity(id)
                    true
                }
        ) {
            is Outcome.Success -> if (result.value) Outcome.Success(Unit) else notFound(id)
            is Outcome.Failure -> result
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> = setDeleted(id, clock.now().toEpochMilliseconds())

    override suspend fun restore(id: String): Outcome<Unit> = setDeleted(id, null)

    private suspend fun setDeleted(id: String, deletedAt: Long?): Outcome<Unit> =
        database.write(dispatchers) {
            if (entries.selectById(id).executeAsOneOrNull() == null) return@write
            entries.setDeleted(deletedAt = deletedAt, updatedAt = clock.now().toEpochMilliseconds(), id = id)
            ledger.recordActivity(id)
        }

    override fun observe(id: String): Flow<Activity?> =
        combine(
            entries.selectById(id).asFlow().mapToOneOrNull(dispatchers.io),
            attributions.selectForActivity(id).asFlow().mapToList(dispatchers.io),
        ) { row, links -> row?.takeIf { it.deleted_at == null }?.toDomain(links) }

    override suspend fun annotate(id: String, outcome: ActivityOutcome, notes: String): Outcome<Unit> =
        database.write(dispatchers) {
            if (entries.selectById(id).executeAsOneOrNull() == null) return@write
            entries.annotate(
                outcome = outcome.name,
                notes = notes,
                updatedAt = clock.now().toEpochMilliseconds(),
                id = id,
            )
            ledger.recordActivity(id)
        }

    private fun notFound(id: String) = Outcome.Failure(AppError.NotFound("activity", id))
}
