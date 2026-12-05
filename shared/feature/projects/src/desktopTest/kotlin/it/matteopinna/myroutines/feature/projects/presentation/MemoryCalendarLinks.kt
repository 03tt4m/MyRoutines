package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.DependencyKind
import it.matteopinna.myroutines.feature.tasks.domain.DependencyNode
import it.matteopinna.myroutines.feature.tasks.domain.DependencyOperator
import it.matteopinna.myroutines.feature.tasks.domain.DependencyRepository
import it.matteopinna.myroutines.feature.tasks.domain.TaskDependencies
import it.matteopinna.myroutines.notifications.domain.Reminder
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import it.matteopinna.myroutines.notifications.domain.ReminderTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class MemoryStore : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** The editor only hands the dependencies to the task actions, which these cases never block. */
internal object NoDependencies : DependencyRepository {
    override fun observe(taskId: String): Flow<TaskDependencies> = flowOf()

    override fun observeTree(taskId: String): Flow<DependencyNode?> = flowOf(null)

    override suspend fun saveTree(taskId: String, node: DependencyNode?) = error("unused")

    override suspend fun add(taskId: String, prerequisiteId: String, kind: DependencyKind) = error("unused")

    override suspend fun setKind(dependencyId: String, kind: DependencyKind) = error("unused")

    override suspend fun setOperator(taskId: String, operator: DependencyOperator) = error("unused")

    override suspend fun remove(dependencyId: String) = error("unused")
}

internal object NoReminders : ReminderRepository {
    override fun observeAll(): Flow<List<Reminder>> = flowOf(emptyList())

    override fun observe(target: ReminderTarget): Flow<List<ReminderSpec>> = flowOf(emptyList())

    override suspend fun replace(target: ReminderTarget, specs: List<ReminderSpec>): Outcome<Unit> =
        Outcome.Success(Unit)
}

internal class MemoryCalendarLinks : ProjectCalendarLinkRepository {
    val values = MutableStateFlow<Map<ProjectCalendarEventReference, String>>(emptyMap())

    override fun observeProjects(): Flow<List<ProjectCalendarProject>> = flowOf(emptyList())

    override fun observeProjectEventLinks(projectId: String): Flow<List<ProjectCalendarLink>> =
        values.map { all ->
            all.filterValues { it == projectId }.keys.map { ProjectCalendarLink(it.encode(), it) }
        }

    override fun observeProjectId(reference: ProjectCalendarEventReference): Flow<String?> =
        values.map { it[reference] }

    override suspend fun setProject(reference: ProjectCalendarEventReference, projectId: String?): Outcome<Unit> {
        values.value = if (projectId == null) values.value - reference else values.value + (reference to projectId)
        return Outcome.Success(Unit)
    }
}
