package it.matteopinna.myroutines.database

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.Movement
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val ENTITY_PLACE = "place"
private const val ENTITY_MOVEMENT = "movement"

internal class SqlPlaceRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val dispatchers: AppDispatchers,
    private val clock: Clock,
) : PlaceRepository {
    private val places = database.placeQueries
    private val movements = database.movementQueries
    private val tasks = TaskSync(database, outbox, clock)

    override fun observeAllPlaces(): Flow<List<Place>> =
        places.selectAll().asFlow().mapToList(dispatchers.io)

    override fun observePlace(id: String): Flow<Place?> =
        places.selectById(id).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
            row?.takeIf { it.deleted_at == null }
        }

    override fun observeMovements(fromPlaceId: String?, toPlaceId: String?): Flow<List<Movement>> =
        movements.selectAll().asFlow().mapToList(dispatchers.io).map { rows ->
            rows
                .filter { it.deleted_at == null }
                .filter { fromPlaceId == null || it.from_place_id == fromPlaceId }
                .filter { toPlaceId == null || it.to_place_id == toPlaceId }
        }

    override fun observeMovement(id: String): Flow<Movement?> =
        movements.selectById(id).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
            row?.takeIf { it.deleted_at == null }
        }

    override suspend fun savePlace(place: Place): Outcome<String> {
        if (place.title.isBlank()) return invalid("title", AppError.Validation.Reason.MISSING_TEXT)
        return database.write(dispatchers) { putPlace(place.copy(title = place.title.trim()), now()) }
    }

    override suspend fun saveMovement(movement: Movement): Outcome<String> {
        val valid =
            movement.duration_minutes > 0 &&
                movement.from_place_id != movement.to_place_id &&
                isLive(movement.from_place_id) &&
                isLive(movement.to_place_id)
        if (!valid) return invalid("movement", AppError.Validation.Reason.OUT_OF_RANGE)
        return database.write(dispatchers) { putMovement(movement, now()) }
    }

    override suspend fun deletePlace(placeId: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            database.taskQueries.selectIdsForPlace(placeId).executeAsList().forEach { taskId ->
                database.taskQueries.clearPlace(placeId = placeId, updatedAt = now, id = taskId)
                tasks.record(taskId)
            }
            movements.selectIdsForPlace(placeId).executeAsList().forEach { movementId ->
                movements.setDeleted(deletedAt = now, updatedAt = now, id = movementId)
                recordMovement(movementId)
            }
            places.setDeleted(deletedAt = now, updatedAt = now, id = placeId)
            recordPlace(placeId)
        }

    private fun isLive(placeId: String): Boolean =
        places.selectById(placeId).executeAsOneOrNull()?.let { it.deleted_at == null } == true

    private fun invalid(field: String, reason: AppError.Validation.Reason): Outcome<Nothing> =
        Outcome.Failure(AppError.Validation(field, "Invalid $field", reason))

    override suspend fun deleteMovement(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            movements.setDeleted(deletedAt = now(), updatedAt = now(), id = id)
            recordMovement(id)
        }

    private fun putPlace(place: Place, now: Long): String {
        val existing = place.id.takeIf { it.isNotBlank() }?.let { places.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        if (existing == null) {
            places.insert(id = id, title = place.title, address = place.address, created_at = now, updated_at = now)
        } else {
            places.update(title = place.title, address = place.address, updatedAt = now, id = id)
        }
        recordPlace(id)
        return id
    }

    private fun putMovement(movement: Movement, now: Long): String {
        // One trip per route: saving it again changes the one there.
        val existing =
            movement.id.takeIf { it.isNotBlank() }?.let { movements.selectById(it).executeAsOneOrNull() }
                ?: movements.selectForRoute(movement.from_place_id, movement.to_place_id).executeAsList().firstOrNull()
        val id = existing?.id ?: ids.newId()
        if (existing == null) {
            movements.insert(
                id = id,
                from_place_id = movement.from_place_id,
                to_place_id = movement.to_place_id,
                duration_minutes = movement.duration_minutes.toLong(),
                created_at = now,
                updated_at = now,
                mode = movement.mode,
            )
        } else {
            movements.update(
                fromPlaceId = movement.from_place_id,
                toPlaceId = movement.to_place_id,
                durationMinutes = movement.duration_minutes.toLong(),
                mode = movement.mode,
                updatedAt = now,
                id = id,
            )
        }
        recordMovement(id)
        return id
    }

    private fun recordPlace(id: String) {
        val row = places.selectById(id).executeAsOne()
        outbox.record(ENTITY_PLACE, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }

    private fun recordMovement(id: String) {
        val row = movements.selectById(id).executeAsOne()
        outbox.record(ENTITY_MOVEMENT, row.id, row.version, SyncOperation.UPSERT, "", 1L)
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}

/** Factory: creates a [PlaceRepository] backed by SQLDelight. */
fun placeRepository(
    database: MyRoutinesDatabase,
    outbox: SyncOutbox,
    ids: IdGenerator,
    dispatchers: AppDispatchers,
    clock: Clock,
): PlaceRepository =
    SqlPlaceRepository(database, outbox, ids, dispatchers, clock)
