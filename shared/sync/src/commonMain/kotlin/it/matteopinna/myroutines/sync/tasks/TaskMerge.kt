package it.matteopinna.myroutines.sync.tasks

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class TaskField { TITLE, NOTES, DUE, COMPLETED }

/** The values that lost a merge, for the fields both sides had changed. */
@Serializable
internal data class LostValues(
    val fields: Set<TaskField>,
    val values: TaskSnapshot,
    /** True when the losing side was the app. */
    val fromApp: Boolean,
)

internal data class MergedTask(
    val result: TaskSnapshot,
    val lost: LostValues?,
)

/**
 * Field by field (ADR 0016): a field changed on one side only wins; changed on both in different ways, the
 * newer change wins and the other value is kept aside. [base] is what both sides last agreed on.
 */
internal fun mergeTask(base: TaskSnapshot, app: TaskSnapshot, google: TaskSnapshot, appNewer: Boolean): MergedTask {
    val clashes = mutableSetOf<TaskField>()

    fun <T> pick(field: TaskField, read: (TaskSnapshot) -> T): T {
        val mine = read(app)
        val theirs = read(google)
        val before = read(base)
        return when {
            mine == theirs -> mine
            mine == before -> theirs
            theirs == before -> mine
            else -> (if (appNewer) mine else theirs).also { clashes += field }
        }
    }
    val result =
        TaskSnapshot(
            title = pick(TaskField.TITLE) { it.title },
            notes = pick(TaskField.NOTES) { it.notes },
            due = pick(TaskField.DUE) { it.due },
            completed = pick(TaskField.COMPLETED) { it.completed },
        )
    val lost = clashes.takeIf { it.isNotEmpty() }?.let { LostValues(it, if (appNewer) google else app, !appNewer) }
    return MergedTask(result, lost)
}

private val lostJson = Json { ignoreUnknownKeys = true }

internal fun LostValues.encode(): String = lostJson.encodeToString(LostValues.serializer(), this)

internal fun decodeLost(text: String): LostValues? =
    runCatching { lostJson.decodeFromString(LostValues.serializer(), text) }.getOrNull()
