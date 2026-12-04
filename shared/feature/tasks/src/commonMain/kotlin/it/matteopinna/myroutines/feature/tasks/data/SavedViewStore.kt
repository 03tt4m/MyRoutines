package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldFilters
import it.matteopinna.myroutines.feature.tasks.domain.DIFFICULTY_RANGE
import it.matteopinna.myroutines.feature.tasks.domain.FitFilter
import it.matteopinna.myroutines.feature.tasks.domain.ListSetup
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.domain.ScheduleFilter
import it.matteopinna.myroutines.feature.tasks.domain.TaskGrouping
import it.matteopinna.myroutines.feature.tasks.domain.TaskLayout
import it.matteopinna.myroutines.feature.tasks.domain.TaskView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The saved views of the Tasks list, as one JSON list under a shared key (see the app's SettingKeys):
 * a view saved on the phone shows up on Windows too. The whole list travels as one value, so two
 * devices editing it at the same time keep the last write, as every shared setting (ADR 0007).
 */
class SavedViewStore(
    private val store: KeyValueStore,
) {
    fun observe(): Flow<List<SavedTaskView>> = store.observe(KEY).map(::decode)

    suspend fun save(views: List<SavedTaskView>) = store.put(KEY, encode(views))

    companion object {
        const val KEY = "tasks.saved_views"

        private val json = Json { ignoreUnknownKeys = true }

        internal fun encode(views: List<SavedTaskView>): String =
            json.encodeToString(views.map { it.toDto() })

        /** A missing or unreadable value is no saved views; unknown names fall back to the defaults. */
        internal fun decode(value: String?): List<SavedTaskView> {
            if (value.isNullOrBlank()) return emptyList()
            val dtos =
                try {
                    json.decodeFromString<List<SavedViewDto>>(value)
                } catch (_: SerializationException) {
                    return emptyList()
                } catch (_: IllegalArgumentException) {
                    return emptyList()
                }
            return dtos.filter { it.id.isNotBlank() && it.name.isNotBlank() }.map { it.toDomain() }
        }
    }
}

/** Version 1 of the stored shape; enums by name so a renamed constant only resets that field. */
@Serializable
internal data class SavedViewDto(
    val id: String,
    val name: String,
    val view: String? = null,
    val projectId: String? = null,
    val tagId: String? = null,
    val context: String? = null,
    val energy: String? = null,
    val customFieldFilters: Map<String, String> = emptyMap(),
    val grouping: String? = null,
    val customFieldGroupingId: String? = null,
    val layout: String? = null,
    /** Added with ADR 0019: absent in older views, which then filter nothing. */
    val opportunisticOnly: Boolean = false,
    val notStartedOnly: Boolean = false,
    val difficulty: Int? = null,
)

private fun SavedTaskView.toDto() =
    SavedViewDto(
        id = id,
        name = name,
        view = setup.view.name,
        projectId = setup.projectId,
        tagId = setup.tagId,
        context = setup.fit.context?.name,
        energy = setup.fit.energy?.name,
        customFieldFilters = setup.customFieldFilters.selected,
        grouping = setup.grouping.name,
        customFieldGroupingId = setup.customFieldGroupingId,
        layout = setup.layout.name,
        opportunisticOnly = setup.schedule.opportunisticOnly,
        notStartedOnly = setup.schedule.notStartedOnly,
        difficulty = setup.schedule.difficulty,
    )

private fun SavedViewDto.toDomain() =
    SavedTaskView(
        id = id,
        name = name,
        setup =
            ListSetup(
                view = TaskView.entries.firstOrNull { it.name == view } ?: TaskView.ALL,
                // One filter at a time, as on screen: the project wins over the tag.
                projectId = projectId,
                tagId = tagId.takeIf { projectId == null },
                fit =
                    FitFilter(
                        context = WorkContext.entries.firstOrNull { it.name == context },
                        energy = Energy.entries.firstOrNull { it.name == energy },
                    ),
                customFieldFilters = CustomFieldFilters(customFieldFilters),
                grouping = TaskGrouping.fromStorage(grouping),
                customFieldGroupingId = customFieldGroupingId,
                layout = TaskLayout.fromStorage(layout),
                schedule =
                    ScheduleFilter(opportunisticOnly, notStartedOnly, difficulty?.takeIf { it in DIFFICULTY_RANGE }),
            ),
    )
