package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.task.ExternalTaskChange
import it.matteopinna.myroutines.core.task.ExternalTaskWriter
import it.matteopinna.myroutines.core.task.ImportedTask
import it.matteopinna.myroutines.database.task.TaskSync
import it.matteopinna.myroutines.feature.calendar.domain.TaskKindChoice
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

class SqlQuickTasksTest : SqlCalendarRepositoriesFixture() {
    private val unused =
        object : ExternalTaskWriter {
            override suspend fun create(task: ImportedTask): Outcome<Unit> = Outcome.Success(Unit)

            override suspend fun change(id: String, change: ExternalTaskChange): Outcome<Unit> = Outcome.Success(Unit)

            override suspend fun trash(id: String): Outcome<Unit> = Outcome.Success(Unit)
        }

    @Test
    fun dayTimeAndKindAreSavedAndADurationLeavesWithItsKind() =
        runTest {
            val quick =
                SqlQuickTasks(database, dispatchers, TaskSync(database, outbox, clock), unused, IdGenerator { "x" })
            database.taskQueries.insert(
                "a",
                null,
                "Spesa",
                "",
                "TODO",
                0,
                0,
                null,
                0,
                monday.toString(),
                null,
                0,
                null,
                0,
                0,
                null,
                null,
                "TARGET",
                null,
                null,
            )
            val tuesday = monday.plus(1, DateTimeUnit.DAY)

            val before = checkNotNull(quick.load("a"))
            quick.save("a", before.copy(day = tuesday, minute = 600, kind = TaskKindChoice.TIMED, minutes = 45))

            val timed = checkNotNull(quick.load("a"))
            assertEquals(tuesday, timed.day)
            assertEquals(600, timed.minute)
            assertEquals(TaskKindChoice.TIMED, timed.kind)
            assertEquals(45, timed.minutes)

            quick.save("a", timed.copy(kind = TaskKindChoice.QUICK))

            val short = database.taskQueries.selectById("a").executeAsOne()
            assertEquals("QUICK", short.size)
            assertEquals(null, short.estimate_minutes)

            database.placeQueries.insert("casa", "Casa", "Via Roma, 1", 0, 0)
            quick.save("a", checkNotNull(quick.load("a")).copy(title = "Spesa grande", place = "Casa"))

            val placed = database.taskQueries.selectById("a").executeAsOne()
            assertEquals("Spesa grande", placed.title)
            assertEquals("casa", placed.place_id)

            quick.save("a", checkNotNull(quick.load("a")).copy(place = "", day = null, minute = null))

            val unplanned = database.taskQueries.selectById("a").executeAsOne()
            assertEquals(null, unplanned.place_id)
            assertEquals(null, unplanned.planned_date)
        }
}
