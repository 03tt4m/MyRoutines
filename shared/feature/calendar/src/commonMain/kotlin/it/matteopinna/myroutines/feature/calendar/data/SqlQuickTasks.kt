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
                    place =
                        row.place_id
                            ?.let { database.placeQueries.selectById(it).executeAsOneOrNull() }
                            ?.title
                            .orEmpty(),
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
            is Outcome.Success -> if (shape.place.isBlank()) Outcome.Success(id) else putPlace(id, shape.place)
            is Outcome.Failure -> created
        }
    }

    private suspend fun putPlace(id: String, place: String): Outcome<String> =
        database.write(dispatchers) {
            tasks.setPlace(id, placeId(place))
            id
        }

    private fun placeId(name: String): String? =
        database.placeQueries
            .selectAll()
            .executeAsList()
            .firstOrNull { it.title == name }
            ?.id

    override suspend fun save(id: String, shape: TaskShape): Outcome<Unit> =
        database.write(dispatchers) {
            val row = database.taskQueries.selectById(id).executeAsOne()
            if (shape.title.isNotBlank() && shape.title != row.title) tasks.rename(id, shape.title)
            val day = shape.day?.toString()
            if (day != row.planned_date || shape.minute != row.planned_minute?.toInt()) {
                if (day == null) tasks.setPlannedDate(id, null) else tasks.planAt(id, day, shape.minute)
            }
            tasks.setShape(id, shape.kind.name, shape.timedMinutes)
            val before =
                row.place_id
                    ?.let {
                        database.placeQueries
                            .selectById(
                                it,
                            ).executeAsOneOrNull()
                    }?.title
                    .orEmpty()
            // Places may share a name: the link is touched only when the name on the card changed.
            if (shape.place != before) tasks.setPlace(id, placeId(shape.place))
        }

    private val TaskShape.timedMinutes: Int? get() = minutes.takeIf { kind == TaskKindChoice.TIMED }
}
