package it.matteopinna.myroutines.notifications.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepeat
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import it.matteopinna.myroutines.database.Reminder as ReminderRow

internal class SqlReminderRepository(
    private val database: MyRoutinesDatabase,
    private val payloads: NotificationPayloads,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : ReminderRepository {
    private val queries = database.reminderQueries

    override fun observeAll(): Flow<List<Reminder>> =
        queries
            .selectActive()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.mapNotNull { it.toDomain() } }

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> =
        queries
            .selectForTarget(target.type.name, target.id)
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.mapNotNull { it.toDomain()?.spec } }

    /** Keeps the rows that did not change, so their history and sync versions stay put. */
    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> =
        database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val wanted = specs.map { it.normalized() }.distinct().toMutableList()
            queries.selectForTarget(target.type.name, target.id).executeAsList().forEach { row ->
                val spec = row.toDomain()?.spec
                if (spec != null && wanted.remove(spec)) return@forEach
                queries.setDeleted(deletedAt = now, updatedAt = now, id = row.id)
                payloads.record(queries.selectById(row.id).executeAsOne())
            }
            wanted.forEach { spec ->
                val id = ids.newId()
                queries.insert(
                    id = id,
                    target_type = target.type.name,
                    target_id = target.id,
                    anchor = spec.anchor.name,
                    offset_minutes = spec.offsetMinutes.toLong(),
                    at_minute = spec.atMinute?.toLong(),
                    important = if (spec.important) 1 else 0,
                    created_at = now,
                    updated_at = now,
                )
                spec.repeat?.let {
                    queries.setRepeat(
                        repeatMinutes = it.everyMinutes.toLong(),
                        repeatTimes = it.times.toLong(),
                        escalate = if (it.escalate) 1 else 0,
                        id = id,
                    )
                }
                payloads.record(queries.selectById(id).executeAsOne())
            }
        }

    private fun ReminderSpec.normalized(): ReminderSpec =
        copy(offsetMinutes = offsetMinutes.coerceIn(0, ReminderSpec.MAX_OFFSET_MINUTES), repeat = repeat?.normalized())
}

internal fun ReminderRow.toDomain(): Reminder? {
    val type = ReminderTargetType.fromStorage(target_type) ?: return null
    return Reminder(
        id = id,
        target = ReminderTarget(type, target_id),
        spec =
            ReminderSpec(
                anchor = ReminderAnchor.fromStorage(anchor),
                offsetMinutes = offset_minutes.toInt(),
                atMinute = at_minute?.toInt(),
                important = important != 0L,
                repeat = ReminderRepeat.fromStorage(repeat_minutes, repeat_times, escalate),
            ),
    )
}
