package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.Timer_preset
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.PomodoroSettings
import it.matteopinna.myroutines.feature.timer.domain.PresetRepository
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlin.time.Clock

internal class SqlPresetRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : PresetRepository,
    PresetLookup {
    private val presets = database.timerPresetQueries

    override fun observeAll(): Flow<List<TimerPreset>> =
        presets
            .selectAll()
            .asFlow()
            .onStart { withContext(dispatchers.io) { ensureBuiltIns() } }
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(id: String?): TimerPreset =
        withContext(dispatchers.io) {
            ensureBuiltIns()
            id?.let { presets.selectById(it).executeAsOneOrNull() }?.takeIf { it.deleted_at == null }?.toDomain()
                ?: presets
                    .selectAll()
                    .executeAsList()
                    .firstOrNull()
                    ?.toDomain()
                ?: TimerPreset.BUILT_IN.first()
        }

    override fun settingsFor(presetId: String?): PomodoroSettings =
        presetId?.let { presets.selectById(it).executeAsOneOrNull() }?.toDomain()?.settings ?: PomodoroSettings()

    override suspend fun save(preset: TimerPreset): Outcome<String> {
        preset.validate()?.let { return Outcome.Failure(it) }
        return database.write(dispatchers) {
            val now = clock.now().toEpochMilliseconds()
            val existing = preset.id.takeIf { it.isNotBlank() }?.let { presets.selectById(it).executeAsOneOrNull() }
            val id =
                if (existing != null) {
                    presets.update(
                        name = preset.name.trim(),
                        mode = preset.mode.name,
                        workMinutes = preset.workMinutes.toLong(),
                        shortBreakMinutes = preset.shortBreakMinutes.toLong(),
                        longBreakMinutes = preset.longBreakMinutes.toLong(),
                        cycles = preset.cycles.toLong(),
                        autoStartBreak = preset.autoStartBreak.toLong(),
                        autoStartWork = preset.autoStartWork.toLong(),
                        updatedAt = now,
                        id = existing.id,
                    )
                    existing.id
                } else {
                    val newId = ids.newId()
                    insert(preset.copy(id = newId), presets.maxPosition().executeAsOne() + 1, now)
                    newId
                }
            record(id)
            id
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> =
        database
            .write(dispatchers) {
                if (presets.selectAll().executeAsList().size <= 1) {
                    throw IllegalStateException("At least one preset must remain")
                }
                presets.setDeleted(
                    deletedAt = clock.now().toEpochMilliseconds(),
                    updatedAt = clock.now().toEpochMilliseconds(),
                    id = id,
                )
                record(id)
            }.let { outcome ->
                if (outcome is Outcome.Failure && outcome.error is AppError.Storage) {
                    Outcome.Failure(AppError.Conflict(outcome.error.message))
                } else {
                    outcome
                }
            }

    /** First run on this device: the shipped presets, with the same ids everywhere. */
    private fun ensureBuiltIns() {
        if (presets.countAll().executeAsOne() > 0) return
        val now = clock.now().toEpochMilliseconds()
        database.transaction {
            TimerPreset.BUILT_IN.forEachIndexed { index, preset -> insert(preset, index.toLong(), now) }
        }
    }

    private fun insert(preset: TimerPreset, position: Long, now: Long) {
        presets.insertOrIgnore(
            id = preset.id,
            name = preset.name.trim(),
            mode = preset.mode.name,
            work_minutes = preset.workMinutes.toLong(),
            short_break_minutes = preset.shortBreakMinutes.toLong(),
            long_break_minutes = preset.longBreakMinutes.toLong(),
            cycles = preset.cycles.toLong(),
            auto_start_break = preset.autoStartBreak.toLong(),
            auto_start_work = preset.autoStartWork.toLong(),
            position = position,
            created_at = now,
            updated_at = now,
        )
    }

    private fun record(id: String) {
        val row = presets.selectById(id).executeAsOne()
        outbox.record(
            TimerPayloads.TIMER_PRESET,
            row.id,
            row.version,
            SyncOperation.UPSERT,
            TimerPayloads.preset(row),
            TimerPayloads.VERSION,
        )
    }
}

private fun Boolean.toLong(): Long = if (this) 1L else 0L

private fun Timer_preset.toDomain() =
    TimerPreset(
        id = id,
        name = name,
        mode = FocusMode.fromStorage(mode),
        workMinutes = work_minutes.toInt(),
        shortBreakMinutes = short_break_minutes.toInt(),
        longBreakMinutes = long_break_minutes.toInt(),
        cycles = cycles.toInt(),
        autoStartBreak = auto_start_break != 0L,
        autoStartWork = auto_start_work != 0L,
    )
