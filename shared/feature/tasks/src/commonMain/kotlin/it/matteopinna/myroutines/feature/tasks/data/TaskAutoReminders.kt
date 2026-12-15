package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.auto_group_none
import it.matteopinna.myroutines.notifications.domain.AnchorOccurrence
import it.matteopinna.myroutines.notifications.domain.AutoCandidate
import it.matteopinna.myroutines.notifications.domain.AutoGroup
import it.matteopinna.myroutines.notifications.domain.AutoKind
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderTargetType
import it.matteopinna.myroutines.notifications.domain.timeOfDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString

private const val NO_CATEGORY = "task:none"

/** The task categories the automatic reminders can be set for, and the open tasks of each with a day to ring for. */
internal class TaskAutoReminders(
    private val database: MyRoutinesDatabase,
    private val zones: ZoneProvider,
    private val dispatchers: AppDispatchers,
) : AutoReminderSource {
    override fun observeChanges(): Flow<Unit> =
        database.taskQueries
            .selectOpenTitles()
            .asFlow()
            .map { }

    override fun observeGroups(): Flow<List<AutoGroup>> =
        database.labelQueries
            .selectCategories()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { categories ->
                categories.map { AutoGroup("task:${it.id}", it.name, AutoKind.TASKS) } +
                    AutoGroup(NO_CATEGORY, getString(Res.string.auto_group_none), AutoKind.TASKS)
            }

    override suspend fun candidates(from: LocalDate, to: LocalDate): List<AutoCandidate> =
        withContext(dispatchers.io) {
            val zone = zones.current()
            database.taskQueries
                .selectOpenAnchors(from.toString(), to.toString())
                .executeAsList()
                .flatMap { row ->
                    val group = row.category_id?.let { "task:$it" } ?: NO_CATEGORY
                    listOfNotNull(
                        anchor(row.due_date, row.due_minute, ReminderAnchor.DUE),
                        anchor(row.planned_date, row.planned_minute, ReminderAnchor.PLANNED),
                    ).filter { (_, day, _) -> day in from..to }
                        .map { (kind, day, minute) ->
                            val time = minute?.let { timeOfDay(it.toInt()) }
                            AutoCandidate(
                                group,
                                ReminderTargetType.TASK,
                                AnchorOccurrence(row.id, kind, day, time, zone, row.title),
                            )
                        }
                }
        }

    private fun anchor(date: String?, minute: Long?, kind: ReminderAnchor): Triple<ReminderAnchor, LocalDate, Long?>? =
        date?.let { Triple(kind, LocalDate.parse(it), minute) }
}
