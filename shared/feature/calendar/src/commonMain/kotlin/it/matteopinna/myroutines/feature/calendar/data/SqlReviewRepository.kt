package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.work.expectedMinutes
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Plan_review
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.ReviewRepository
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlanTier
import it.matteopinna.myroutines.feature.calendar.domain.review.LoggedActivity
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewTask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/** Reads tasks, the ledger and Planner blocks from the shared schema (ADR 0002); writes reviews and planned days. */
internal class SqlReviewRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val tasks: TaskSync,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ReviewRepository {
    private val reviews = database.planReviewQueries

    override fun observe(kind: ReviewKind, periodStart: LocalDate): Flow<PlanReview?> =
        reviews
            .selectFor(kind.name, periodStart.toString())
            .asFlow()
            .mapToOneOrNull(dispatchers.io)
            .map { it?.toDomain() }

    override suspend fun save(review: PlanReview): Outcome<Unit> {
        val rating = review.rating
        if (rating != null && rating !in PlanReview.MIN_RATING..PlanReview.MAX_RATING) {
            return Outcome.Failure(
                AppError.Validation("rating", "Rating out of range", AppError.Validation.Reason.OUT_OF_RANGE),
            )
        }
        return database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val existing = reviews.selectByPeriod(review.kind.name, review.periodStart.toString()).executeAsOneOrNull()
            val id =
                if (existing == null) {
                    ids.newId().also {
                        reviews.insert(
                            id = it,
                            kind = review.kind.name,
                            period_start = review.periodStart.toString(),
                            state = review.state.name,
                            rating = rating?.toLong(),
                            note = review.note.trim(),
                            created_at = now,
                            updated_at = now,
                        )
                    }
                } else {
                    reviews.update(
                        state = review.state.name,
                        rating = rating?.toLong(),
                        note = review.note.trim(),
                        updatedAt = now,
                        id = existing.id,
                    )
                    existing.id
                }
            val row = reviews.selectById(id).executeAsOne()
            outbox.record(
                ENTITY,
                id,
                row.version,
                SyncOperation.UPSERT,
                json.encodeToString(row.toPayload()),
                PAYLOAD_VERSION,
            )
        }
    }

    override fun observeTasks(day: LocalDate, zone: TimeZone): Flow<List<ReviewTask>> {
        val from = day.atStartOfDayIn(zone).toEpochMilliseconds()
        val to = day.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
        return database.taskQueries
            .selectForReview(day = day.toString(), from = from, to = to)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map { row ->
                    val completedAt = row.completed_at
                    ReviewTask(
                        id = row.id,
                        title = row.title,
                        done = row.state == "COMPLETED",
                        completedOnDay = row.state == "COMPLETED" && completedAt in from until to,
                        plannedDate = row.planned_date?.let(LocalDate::parse),
                        dueDate = row.due_date?.let(LocalDate::parse),
                        estimateMinutes =
                            expectedMinutes(
                                row.estimate_minutes?.toInt(),
                                row.estimate_min_minutes?.toInt(),
                                row.estimate_max_minutes?.toInt(),
                            ),
                        trackedMinutes = ((row.tracked_ms ?: 0L) / MINUTE_MS).toInt(),
                        tier = PlanTier.fromStorage(row.tier),
                        hasPlannerBlock = row.has_block != 0L,
                    )
                }
            }
    }

    override fun observeActivity(day: LocalDate, zone: TimeZone): Flow<List<LoggedActivity>> =
        database.activityEntryQueries
            .selectBetween(
                from = day.atStartOfDayIn(zone).toEpochMilliseconds(),
                to = day.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds(),
            ).asFlow()
            .mapToList(dispatchers.io)
            .map { rows ->
                rows.map {
                    LoggedActivity(
                        title = it.title,
                        taskId = it.task_id,
                        routineId = it.routine_id,
                        minutes = (it.duration_ms / MINUTE_MS).toInt(),
                        interruptions = it.interruptions.toInt(),
                        focus = it.source == FOCUS_SOURCE,
                    )
                }
            }

    override fun observePlannedMinutes(day: LocalDate): Flow<Int> =
        database.calendarEventQueries
            .selectPlannerBlocks(day.toString())
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.sumOf { ((it.end_minute ?: 0L) - (it.start_minute ?: 0L)).toInt().coerceAtLeast(0) } }

    override suspend fun setPlannedDates(changes: Map<String, LocalDate?>): Outcome<Unit> =
        database.write(dispatchers) {
            changes.forEach { (id, day) -> tasks.setPlannedDate(id, day?.toString()) }
        }

    override suspend fun skipTasks(ids: List<String>): Outcome<Map<String, String>> =
        database.write(dispatchers) { ids.associateWith { tasks.setState(it, STATE_CANCELLED, REASON_SKIPPED) } }

    override suspend fun restoreStates(states: Map<String, String>): Outcome<Unit> =
        database.write(dispatchers) { states.forEach { (id, state) -> tasks.setState(id, state, REASON_RESTORED) } }

    private companion object {
        const val STATE_CANCELLED = "CANCELLED"
        const val REASON_SKIPPED = "SKIPPED"
        const val REASON_RESTORED = "RESTORED"
        const val ENTITY = "plan_review"
        const val PAYLOAD_VERSION = 1L
        const val MINUTE_MS = 60_000L

        /** Timer sessions: the time spent in Focus, Pomodoro or a stopwatch. */
        const val FOCUS_SOURCE = "TIMER"
        val json = Json { encodeDefaults = true }
    }
}

private fun Plan_review.toDomain() =
    PlanReview(
        kind = ReviewKind.valueOf(kind),
        periodStart = LocalDate.parse(period_start),
        state = ReviewState.entries.firstOrNull { it.name == state } ?: ReviewState.DONE,
        rating = rating?.toInt(),
        note = note,
    )

@Serializable
private data class PlanReviewPayload(
    val id: String,
    val kind: String,
    val periodStart: String,
    val state: String,
    val rating: Long?,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

private fun Plan_review.toPayload() =
    PlanReviewPayload(id, kind, period_start, state, rating, note, created_at, updated_at, deleted_at, version)
