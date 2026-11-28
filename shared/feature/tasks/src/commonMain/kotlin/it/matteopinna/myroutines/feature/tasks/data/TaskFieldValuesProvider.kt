package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus

/**
 * Caches the custom-field values of live tasks (taskId -> fieldId -> value) so the data layer can
 * evaluate `FieldIs` dependency conditions synchronously (ADR 0012). The snapshot refreshes on every
 * store change; a consumer with no provider simply treats fields as absent.
 */
internal class TaskFieldValuesProvider(
    repository: CustomFieldRepository,
    dispatchers: AppDispatchers,
) {
    @Volatile
    private var snapshot: Map<String, Map<String, String>> = emptyMap()

    init {
        CoroutineScope(dispatchers.io + SupervisorJob()).launch {
            repository.observeTaskValues().collect { snapshot = it }
        }
    }

    fun get(entityId: String, fieldId: String): String? = snapshot[entityId]?.get(fieldId)
}
