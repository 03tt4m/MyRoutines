package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.ParentCompletion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Shared by every device: what happens when a parent is completed is a habit of the person. */
class ParentCompletionSettings(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<ParentCompletion> = store.observe(KEY).map(ParentCompletion::fromStorage)

    /** A project's own choice wins over the general one (spec §12 precedence). */
    suspend fun current(projectId: String? = null): ParentCompletion =
        projectId?.let { observeProject(it).first() } ?: observe().first()

    /** Null when the project follows the general choice. */
    fun observeProject(projectId: String): Flow<ParentCompletion?> =
        store.observe(PROJECTS_KEY).map { overrides(it)[projectId] }

    suspend fun setProject(projectId: String, value: ParentCompletion?) {
        val current = overrides(store.observe(PROJECTS_KEY).first())
        val next = if (value == null) current - projectId else current + (projectId to value)
        store.put(PROJECTS_KEY, next.entries.joinToString(",") { "${it.key}=${it.value.name}" })
    }

    private fun overrides(raw: String?): Map<String, ParentCompletion> =
        raw
            .orEmpty()
            .split(',')
            .filter { '=' in it }
            .associate { it.substringBefore('=') to ParentCompletion.fromStorage(it.substringAfter('=')) }

    suspend fun set(value: ParentCompletion) = store.put(KEY, value.name)

    companion object {
        const val KEY = "tasks.parent_completion"
        const val PROJECTS_KEY = "tasks.parent_completion.projects"
    }
}
