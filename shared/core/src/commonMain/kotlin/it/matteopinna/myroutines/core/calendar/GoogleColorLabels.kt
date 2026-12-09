package it.matteopinna.myroutines.core.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** What the user calls one of Google's event colours, and the category it stands for, if any. */
data class GoogleColorLabel(
    val colorId: String,
    val label: String,
    val categoryId: String?,
)

/**
 * The names and categories the user gives to the eleven Google event colours, as in Google Calendar. A colour
 * with a category colours the events of that category on Google, and an event of that colour becomes a task of
 * that category: the category decides the colour, never the other way round on its own.
 */
class GoogleColorLabels(
    private val settings: KeyValueStore,
) {
    fun observe(): Flow<Map<String, GoogleColorLabel>> =
        combine(
            GoogleEventColors.all.map { color ->
                combine(
                    settings.observe(labelKey(color.id)),
                    settings.observe(categoryKey(color.id)),
                ) { label, category ->
                    GoogleColorLabel(color.id, label.orEmpty(), category?.takeIf { it.isNotBlank() })
                }
            },
        ) { labels -> labels.associateBy { it.colorId } }

    suspend fun current(): Map<String, GoogleColorLabel> = observe().first()

    suspend fun setLabel(colorId: String, label: String) = settings.put(labelKey(colorId), label.trim())

    suspend fun setCategory(colorId: String, categoryId: String?) =
        settings.put(
            categoryKey(colorId),
            categoryId.orEmpty(),
        )

    /** The colorId an event of one of [categoryIds] takes on Google; the first colour in palette order wins. */
    suspend fun colorOf(categoryIds: Collection<String>): String? {
        if (categoryIds.isEmpty()) return null
        val labels = current()
        return GoogleEventColors.all.firstOrNull { labels[it.id]?.categoryId in categoryIds }?.id
    }

    /** The category a Google event of colour [colorId] belongs to. */
    suspend fun categoryOf(colorId: String?): String? = colorId?.let { current()[it]?.categoryId }

    private fun labelKey(colorId: String) = "calendar.color.$colorId.label"

    private fun categoryKey(colorId: String) = "calendar.color.$colorId.category"
}
