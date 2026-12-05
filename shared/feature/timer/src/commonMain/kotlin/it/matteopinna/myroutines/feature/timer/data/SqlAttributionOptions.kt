package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.ledger.AttributionTarget
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption
import it.matteopinna.myroutines.feature.timer.domain.AttributionOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Reads names straight from the shared schema, so the timer does not depend on other features. */
internal class SqlAttributionOptions(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : AttributionOptions {
    override fun observe(): Flow<List<AttributionOption>> =
        combine(
            database.taskQueries
                .selectOpenTitles()
                .asFlow()
                .mapToList(dispatchers.io),
            database.projectQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io),
            database.routineQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io),
            database.goalQueries
                .selectAll()
                .asFlow()
                .mapToList(dispatchers.io),
        ) { tasks, projects, routines, goals ->
            tasks.map { AttributionOption(AttributionTarget.TASK, it.id, it.title) } +
                projects.map { AttributionOption(AttributionTarget.PROJECT, it.id, it.name) } +
                routines.map { AttributionOption(AttributionTarget.ROUTINE, it.id, it.title) } +
                goals.map { AttributionOption(AttributionTarget.GOAL, it.id, it.title) }
        }
}
