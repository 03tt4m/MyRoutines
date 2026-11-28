package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.rule.EmptyRuleContextProvider
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.task.DependencyBlocker
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.DependencyEvaluator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyTreeRuleCodec
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Tasks blocked by their nested dependency tree, for the Planner (ADR 0002/0006). */
internal class SqlDependencyBlocker(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val fieldValues: TaskFieldValuesProvider? = null,
    private val signals: RuleContextProvider = EmptyRuleContextProvider,
) : DependencyBlocker {
    private val fields: (String, String) -> String? =
        fieldValues?.let { provider -> { id, fieldId -> provider.get(id, fieldId) } } ?: { _, _ -> null }

    override fun observeBlocked(): Flow<Set<String>> =
        combine(
            database.taskQueries
                .selectTreeTasks()
                .asFlow()
                .mapToList(dispatchers.io),
            database.taskQueries
                .selectAllStates()
                .asFlow()
                .mapToList(dispatchers.io),
        ) { treeRows, stateRows ->
            val states = stateRows.associate { it.id to TaskState.fromStorage(it.state) }
            val state = { id: String -> states[id] ?: TaskState.TODO }
            treeRows.mapNotNullTo(mutableSetOf()) { row ->
                val node = DependencyTreeRuleCodec.decode(row.dependency_tree)
                row.id.takeIf { node != null && DependencyEvaluator.isBlocked(node, state, fields, signals) }
            }
        }
}
