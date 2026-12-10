package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.calendar.domain.QuickTasks
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import it.matteopinna.myroutines.feature.calendar.domain.TaskShape
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

private const val USUAL_MINUTES = 30

internal class SqlQuickTasks(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val tasks: TaskSync,
    private val writer: ExternalTaskWriter,
    private val ids: IdGenerator,
) : QuickTasks {
    override suspend fun load(id: String): TaskShape? =
        withContext(dispatchers.io) {
            database.taskQueries.selectById(id).executeAsOneOrNull()?.let { row ->
                TaskShape(
                    title = row.title,
                    day = row.planned_date?.let(LocalDate::parse),
                    minute = row.planned_minute?.toInt(),
                    kind = TaskKindChoice.entries.firstOrNull { it.name == row.size } ?: TaskKindChoice.NORMAL,
                    minutes = row.estimate_minutes?.toInt() ?: USUAL_MINUTES,
                )
            }
        }

    override suspend fun create(shape: TaskShape): Outcome<String> {
        val id = ids.newId()
        val task =
            ImportedTask(
                id = id,
                parentId = null,
                title = shape.title,
                notes = "",
                dueDate = null,
                plannedDate = shape.day?.toString(),
                plannedMinute = shape.minute,
                durationMinutes = shape.timedMinutes,
                size = shape.kind.name,
            )
        return when (val created = writer.create(task)) {
            is Outcome.Success -> Outcome.Success(id)
            is Outcome.Failure -> created
        }
    }

    override suspend fun save(id: String, shape: TaskShape): Outcome<Unit> =
        database.write(dispatchers) {
            val day = shape.day
            if (day == null) tasks.setPlannedDate(id, null) else tasks.planAt(id, day.toString(), shape.minute)
            tasks.setShape(id, shape.kind.name, shape.timedMinutes)
        }

    private val TaskShape.timedMinutes: Int? get() = minutes.takeIf { kind == TaskKindChoice.TIMED }
}
