package it.matteopinna.myroutines.notifications.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.notifications.domain.MINUTES_PER_DAY
import it.matteopinna.myroutines.notifications.domain.QuietHoursRepository
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.domain.daysFromBits
import it.matteopinna.myroutines.notifications.domain.toBits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

internal class SqlQuietHoursRepository(
    private val database: MyRoutinesDatabase,
    private val payloads: NotificationPayloads,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : QuietHoursRepository {
    private val queries = database.quietPeriodQueries

    override fun observe(): Flow<List<QuietPeriod>> =
        queries.selectActive().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map {
                QuietPeriod(
                    id = it.id,
                    startMinute = it.start_minute.toInt(),
                    endMinute = it.end_minute.toInt(),
                    days = daysFromBits(it.days),
                    enabled = it.enabled != 0L,
                )
            }
        }

    override suspend fun save(period: QuietPeriod): Outcome<Unit> {
        val range = 0 until MINUTES_PER_DAY
        if (period.startMinute !in range || period.endMinute !in range) {
            return Outcome.Failure(AppError.Validation("time", "Out of range", AppError.Validation.Reason.OUT_OF_RANGE))
        }
        if (period.days.isEmpty()) {
            return Outcome.Failure(
                AppError.Validation("days", "No day", AppError.Validation.Reason.INVALID),
            )
        }
        return database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val id = period.id.ifBlank { ids.newId() }
            if (period.id.isBlank()) {
                queries.insert(
                    id = id,
                    start_minute = period.startMinute.toLong(),
                    end_minute = period.endMinute.toLong(),
                    days = period.days.toBits(),
                    enabled = if (period.enabled) 1 else 0,
                    created_at = now,
                    updated_at = now,
                )
            } else {
                queries.update(
                    startMinute = period.startMinute.toLong(),
                    endMinute = period.endMinute.toLong(),
                    days = period.days.toBits(),
                    enabled = if (period.enabled) 1 else 0,
                    updatedAt = now,
                    id = id,
                )
            }
            payloads.record(queries.selectById(id).executeAsOne())
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            queries.setDeleted(deletedAt = now, updatedAt = now, id = id)
            payloads.record(queries.selectById(id).executeAsOne())
        }
}
