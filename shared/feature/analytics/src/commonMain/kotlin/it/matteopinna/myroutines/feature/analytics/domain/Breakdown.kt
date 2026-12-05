package it.matteopinna.myroutines.feature.analytics.domain

private const val PERCENT = 100

/** Drill-down levels (spec §10): Category, then Project, then Task or activity, then its sessions. */
enum class Level {
    CATEGORY,
    PROJECT,
    ITEM,
    SESSION,
}

/**
 * One row of the breakdown. [key] is the id it is grouped by (empty for "none"); [name] is null for the
 * rows without a category or project, which the UI names. [color] indexes the chart palette.
 */
data class Slice(
    val key: String,
    val name: String?,
    val color: Int?,
    val durationMs: Long,
    val sessions: Int,
    val sharePercent: Int,
    val activity: ActivityRecord? = null,
)

/** The choices made so far while drilling down; each one narrows the next level. */
data class DrillPath(
    val category: Slice? = null,
    val project: Slice? = null,
    val item: Slice? = null,
) {
    val level: Level
        get() =
            when {
                item != null -> Level.SESSION
                project != null -> Level.ITEM
                category != null -> Level.PROJECT
                else -> Level.CATEGORY
            }

    fun select(slice: Slice): DrillPath =
        when (level) {
            Level.CATEGORY -> copy(category = slice)
            Level.PROJECT -> copy(project = slice)
            Level.ITEM -> copy(item = slice)
            Level.SESSION -> this
        }

    /** One level up. */
    fun back(): DrillPath =
        when (level) {
            Level.SESSION -> copy(item = null)
            Level.ITEM -> copy(project = null)
            Level.PROJECT -> copy(category = null)
            Level.CATEGORY -> this
        }
}

object Breakdown {
    /** Tasks group by id; activities without a task (spontaneous, routines) group by their title. */
    private fun ActivityRecord.itemKey(): String = taskId?.let { "task:$it" } ?: "title:${title.lowercase()}"

    fun slices(activities: List<ActivityRecord>, path: DrillPath): List<Slice> {
        val selected = activities.flatMap { it.parts() }.filter { it.isOn(path) }
        val total = selected.sumOf { it.durationMs }

        fun share(ms: Long) = if (total > 0) (ms * PERCENT / total).toInt() else 0

        return if (path.level == Level.SESSION) {
            sessions(selected, ::share)
        } else {
            groups(selected, path.level, ::share)
        }
    }

    private fun ActivityRecord.isOn(path: DrillPath): Boolean =
        (path.category == null || (category?.id ?: "") == path.category.key) &&
            (path.project == null || (project?.id ?: "") == path.project.key) &&
            (path.item == null || itemKey() == path.item.key)

    /** Two shares of one entry under the same item are one session. */
    private fun sessions(
        selected: List<ActivityRecord>,
        share: (Long) -> Int,
    ): List<Slice> =
        selected
            .groupBy { it.id }
            .map { (_, parts) -> parts.first().copy(durationMs = parts.sumOf { it.durationMs }) }
            .sortedByDescending { it.start }
            .map { Slice(it.id, it.title, null, it.durationMs, 1, share(it.durationMs), activity = it) }

    private fun groups(
        selected: List<ActivityRecord>,
        level: Level,
        share: (Long) -> Int,
    ): List<Slice> =
        selected
            .groupBy { activity ->
                when (level) {
                    Level.CATEGORY -> activity.category?.id ?: ""
                    Level.PROJECT -> activity.project?.id ?: ""
                    else -> activity.itemKey()
                }
            }.map { (key, list) -> groupSlice(key, list, level, share) }
            .sortedByDescending { it.durationMs }

    private fun groupSlice(
        key: String,
        list: List<ActivityRecord>,
        level: Level,
        share: (Long) -> Int,
    ): Slice {
        val first = list.first()
        val group =
            when (level) {
                Level.CATEGORY -> first.category
                Level.PROJECT -> first.project
                else -> null
            }
        val name = if (level == Level.ITEM) first.taskTitle ?: first.title else group?.name
        val ms = list.sumOf { it.durationMs }
        return Slice(key, name, group?.color, ms, list.distinctBy { it.id }.size, share(ms))
    }
}
