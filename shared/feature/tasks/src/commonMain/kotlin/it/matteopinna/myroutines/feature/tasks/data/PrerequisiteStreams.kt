package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.map
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.tasks.domain.DependencyEvaluator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyTreeRuleCodec
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Open prerequisites per task: the nested tree wins over the flat edges for the tasks that have one. */
internal class PrerequisiteStreams(
    private val database: MyRoutinesDatabase,
    private val dispatchers: AppDispatchers,
    private val fields: (String, String) -> String?,
    private val signals: RuleContextProvider,
) {
    /** Open prerequisites per task from the flat edges, applying OR only to the strict set. */
    private val flatPrerequisites: Flow<Map<String, PrerequisiteSummary>> =
        database.taskDependencyQueries.countOpenPrerequisites().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.groupBy { it.task_id }.mapValues { (_, groups) ->
                val strict = groups.filter { it.kind == DependencyKind.STRICT.name }
                val strictOpen =
                    when {
                        strict.isEmpty() -> {
                            0
                        }

                        strict.any { it.dependency_operator == DependencyOperator.AND.name } -> {
                            strict.sumOf { it.open_count }.toInt()
                        }

                        strict.sumOf { it.closed_count } > 0 -> {
                            0
                        }

                        else -> {
                            strict.sumOf { it.open_count }.toInt()
                        }
                    }
                val recommended =
                    groups
                        .filter { it.kind == DependencyKind.RECOMMENDED.name }
                        .sumOf { it.open_count }
                        .toInt()
                PrerequisiteSummary(
                    strictOpen = strictOpen,
                    recommendedOpen = recommended,
                    operator =
                        DependencyOperator.fromStorage(strict.firstOrNull()?.dependency_operator.orEmpty()),
                )
            }
        }

    /** Tasks with a nested tree: their blocked/confirm state, evaluated against the other tasks' states. */
    private val treeSummaries: Flow<Map<String, PrerequisiteSummary>> =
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
            treeRows.associate { row ->
                val node = DependencyTreeRuleCodec.decode(row.dependency_tree)
                val blocked = node != null && DependencyEvaluator.isBlocked(node, state, fields, signals)
                val confirm = node != null && DependencyEvaluator.needsConfirmation(node, state, fields, signals)
                row.id to
                    PrerequisiteSummary(
                        strictOpen = if (blocked) 1 else 0,
                        recommendedOpen = if (confirm && !blocked) 1 else 0,
                        operator = (node as? DependencyNode.Group)?.operator ?: DependencyOperator.AND,
                    )
            }
        }

    val open: Flow<Map<String, PrerequisiteSummary>> =
        combine(flatPrerequisites, treeSummaries) { flat, tree -> flat + tree }
}
