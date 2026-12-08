package it.matteopinna.myroutines.feature.tasks.presentation.fields

import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** The custom fields of one task or project, with their values, as the editors show them. */
data class FieldsState(
    val fields: List<CustomField> = emptyList(),
    val values: Map<String, String> = emptyMap(),
    val calculated: Map<String, Double?> = emptyMap(),
    val links: List<LinkChoice> = emptyList(),
)

/**
 * The custom values of [entityId] for an editor's view model. What is typed stays in a draft until [commit]
 * ("Salva"); [discard] drops it ("Annulla").
 */
class CustomValues(
    private val repository: CustomFieldRepository,
    private val entityId: String,
    scope: FieldScope,
    private val queue: MessageQueue,
    coroutines: CoroutineScope,
) {
    private val mutableDraft = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Field id to the value typed and not saved yet. */
    val draft: StateFlow<Map<String, String>> = mutableDraft
    private var stored: Map<String, String> = emptyMap()

    val state: StateFlow<FieldsState> =
        combine(
            repository.observeFields(scope),
            repository.observeValues(entityId).onEach { stored = it },
            repository.observeLinkTargets(),
            mutableDraft,
        ) { fields, saved, links, typed ->
            val values = saved + typed
            FieldsState(fields, values, FieldValues.calculated(fields, values), links)
        }.stateIn(coroutines, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FieldsState())

    /** False when [input] is not a valid value for [field]; the draft does not change then. */
    @Suppress("UnusedParameter") // Same shape as the template editor, which saves while typing.
    fun set(field: CustomField, input: String, debounce: Boolean = false): Boolean {
        val value = FieldValues.normalize(field, input) ?: return false
        mutableDraft.update { if (stored[field.id].orEmpty() == value) it - field.id else it + (field.id to value) }
        return true
    }

    suspend fun commit() {
        mutableDraft.value.forEach { (fieldId, value) ->
            queue.reportFailure(repository.setValue(fieldId, entityId, value))
        }
        mutableDraft.value = emptyMap()
    }

    fun discard() {
        mutableDraft.value = emptyMap()
    }
}

/** The filled fields as label and text, for the pages that only show them. */
fun FieldsState.filled(): List<Pair<String, String>> =
    fields.mapNotNull { field ->
        values[field.id]?.takeIf { it.isNotBlank() }?.let { value ->
            field.name to (links.firstOrNull { it.id == value }?.title ?: value)
        }
    }
