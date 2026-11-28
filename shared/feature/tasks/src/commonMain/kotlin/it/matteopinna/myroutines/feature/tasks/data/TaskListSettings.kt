package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * How the Tasks list is shown on this device: a board fits a wide Windows window, a list fits the phone,
 * so the choice stays local (device scope, like the calendar view).
 */
class TaskListSettings(
    private val store: KeyValueStore,
) {
    fun observeGrouping(): Flow<TaskGrouping> = store.observe(KEY_GROUPING).map(TaskGrouping::fromStorage)

    fun observeCustomFieldGroupingId(): Flow<String?> =
        store.observe(KEY_CUSTOM_FIELD_GROUPING_ID).map { it?.takeIf(String::isNotBlank) }

    fun observeLayout(): Flow<TaskLayout> = store.observe(KEY_LAYOUT).map(TaskLayout::fromStorage)

    suspend fun setGrouping(value: TaskGrouping) = store.put(KEY_GROUPING, value.name)

    suspend fun setCustomFieldGroupingId(value: String?) = store.put(KEY_CUSTOM_FIELD_GROUPING_ID, value.orEmpty())

    suspend fun setLayout(value: TaskLayout) = store.put(KEY_LAYOUT, value.name)

    private companion object {
        const val KEY_GROUPING = "tasks.list.grouping"
        const val KEY_CUSTOM_FIELD_GROUPING_ID = "tasks.list.custom_field_grouping_id"
        const val KEY_LAYOUT = "tasks.list.layout"
    }
}
