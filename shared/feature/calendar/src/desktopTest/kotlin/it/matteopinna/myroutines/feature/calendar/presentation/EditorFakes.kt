package it.matteopinna.myroutines.feature.calendar.presentation

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.core.project.ProjectCalendarLink
import it.matteopinna.myroutines.core.project.ProjectCalendarLinkRepository
import it.matteopinna.myroutines.core.project.ProjectCalendarProject
import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class EditorStore : KeyValueStore {
    private val values = MutableStateFlow(emptyMap<String, String>())

    override fun observe(key: String): Flow<String?> = values.map { it[key] }

    override suspend fun put(key: String, value: String) {
        values.value += key to value
    }
}

/** Project links kept in memory: the real ones live in the projects module. */
internal class MemoryProjectLinks : ProjectCalendarLinkRepository {
    val links = MutableStateFlow(emptyMap<ProjectCalendarEventReference, String>())

    override fun observeProjects(): Flow<List<ProjectCalendarProject>> = flowOf(emptyList())

    override fun observeProjectEventLinks(projectId: String): Flow<List<ProjectCalendarLink>> = flowOf(emptyList())

    override fun observeProjectId(reference: ProjectCalendarEventReference): Flow<String?> =
        links.map { it[reference] }

    override suspend fun setProject(reference: ProjectCalendarEventReference, projectId: String?): Outcome<Unit> {
        links.value = if (projectId == null) links.value - reference else links.value + (reference to projectId)
        return Outcome.Success(Unit)
    }
}
