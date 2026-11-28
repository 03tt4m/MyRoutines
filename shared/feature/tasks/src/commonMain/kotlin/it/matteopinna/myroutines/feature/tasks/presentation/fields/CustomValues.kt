package it.matteopinna.myroutines.feature.tasks.presentation.fields

import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The custom fields of one task or project, with their values, as the editors show them. */
data class FieldsState(
    val fields: List<CustomField> = emptyList(),
    val values: Map<String, String> = emptyMap(),
    val calculated: Map<String, Double?> = emptyMap(),
    val links: List<LinkChoice> = emptyList(),
)

/**
 * Reads and writes the custom values of [entityId] for an editor's view model. Typed values are saved shortly
 * after typing stops, like the other text fields of the editors; [flush] saves what is pending.
 */
internal class CustomValues(
    private val repository: CustomFieldRepository,
    private val entityId: String,
    scope: FieldScope,
    private val queue: MessageQueue,
    private val coroutines: CoroutineScope,
) {
    val state: StateFlow<FieldsState> =
        combine(
            repository.observeFields(scope),
            repository.observeValues(entityId),
            repository.observeLinkTargets(),
        ) { fields, values, links ->
            FieldsState(fields, values, FieldValues.calculated(fields, values), links)
        }.stateIn(coroutines, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FieldsState())

    private val pending = mutableMapOf<String, Pair<String, Job>>()

    /** False when [input] is not a valid value for [field]; nothing is saved then. */
    fun set(field: CustomField, input: String, debounce: Boolean = false): Boolean {
        val stored = FieldValues.normalize(field, input) ?: return false
        pending.remove(field.id)?.second?.cancel()
        val job =
            coroutines.launch {
                if (debounce) delay(SAVE_DEBOUNCE_MS)
                pending.remove(field.id)
                queue.reportFailure(repository.setValue(field.id, entityId, stored))
            }
        if (debounce) pending[field.id] = stored to job
        return true
    }

    fun flush() {
        val waiting = pending.toMap()
        pending.clear()
        waiting.forEach { (fieldId, entry) ->
            entry.second.cancel()
            coroutines.launch { queue.reportFailure(repository.setValue(fieldId, entityId, entry.first)) }
        }
    }

    private companion object {
        const val SAVE_DEBOUNCE_MS = 400L
    }
}
