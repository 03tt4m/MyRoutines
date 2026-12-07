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

    /** The most specific choice wins: project, then category, then the general one (spec §12 and E1). */
    suspend fun current(projectId: String? = null, categoryId: String? = null): ParentCompletion =
        projectId?.let { observeProject(it).first() }
            ?: categoryId?.let { observeCategory(it).first() }
            ?: observe().first()

    /** Null when the project follows the more general choices. */
    fun observeProject(projectId: String): Flow<ParentCompletion?> = observeOverride(PROJECTS_KEY, projectId)

    /** Null when the category follows the general choice. */
    fun observeCategory(categoryId: String): Flow<ParentCompletion?> = observeOverride(CATEGORIES_KEY, categoryId)

    suspend fun setProject(projectId: String, value: ParentCompletion?) = put(PROJECTS_KEY, projectId, value)

    suspend fun setCategory(categoryId: String, value: ParentCompletion?) = put(CATEGORIES_KEY, categoryId, value)

    private fun observeOverride(key: String, id: String): Flow<ParentCompletion?> =
        store.observe(key).map { overrides(it)[id] }

    private suspend fun put(key: String, id: String, value: ParentCompletion?) {
        val current = overrides(store.observe(key).first())
        val next = if (value == null) current - id else current + (id to value)
        store.put(key, next.entries.joinToString(",") { "${it.key}=${it.value.name}" })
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
        const val CATEGORIES_KEY = "tasks.parent_completion.categories"
    }
}
