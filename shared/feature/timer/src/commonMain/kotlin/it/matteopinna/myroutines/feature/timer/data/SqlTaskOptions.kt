package it.matteopinna.myroutines.feature.timer.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.timer.domain.TaskOption
import it.matteopinna.myroutines.feature.timer.domain.TaskOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Reads task titles straight from the shared schema, so the timer does not depend on the tasks module. */
internal class SqlTaskOptions(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
) : TaskOptions {
    override fun observeOpen(): Flow<List<TaskOption>> =
        database.taskQueries
            .selectOpenTitles()
            .asFlow()
            .mapToList(dispatchers.io)
            .map { rows -> rows.map { TaskOption(it.id, it.title, isSubtask = it.parent_id != null) } }
}
