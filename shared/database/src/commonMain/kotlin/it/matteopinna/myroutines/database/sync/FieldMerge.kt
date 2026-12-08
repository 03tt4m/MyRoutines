package it.matteopinna.myroutines.database.sync

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Merges two edits of the same row column by column against the copy both started from (ADR 0042). Columns
 * that only make sense together move together.
 */
internal object FieldMerge {
    /** The tables merged this way, each with its groups of columns. The others stay last writer wins. */
    private val groups: Map<String, List<Set<String>>> =
        mapOf(
            "task" to
                listOf(
                    setOf("state", "completed_at"),
                    setOf("due_date", "due_minute", "hard_deadline", "original_due_date", "earliest_date"),
                    setOf("planned_date", "planned_minute"),
                    setOf("parent_id", "position", "project_id", "milestone_id"),
                    setOf("size", "estimate_minutes", "estimate_min_minutes", "estimate_max_minutes"),
                    setOf("remaining_minutes", "remaining_baseline_minutes"),
                    setOf("recurrence_id", "occurrence_date"),
                ),
            "project" to listOf(setOf("start_date", "due_date")),
            "goal" to
                listOf(
                    setOf("state", "state_reason"),
                    setOf("start_date", "due_date"),
                    setOf("minimum_value", "target_value", "ideal_value", "bonus_value", "maximum_value"),
                ),
            "note_item" to emptyList(),
            "checklist_item" to listOf(setOf("parent_id", "section", "position")),
            "place" to emptyList(),
        )

    private val revision = setOf(UPDATED_AT, VERSION)

    fun applies(table: String): Boolean = table in groups

    class Result(
        val row: JsonObject,
        /** Both sides changed the same thing differently: the winner's value stayed. */
        val overlapped: Boolean,
    )

    fun merge(
        table: String,
        base: JsonObject,
        winner: JsonObject,
        loser: JsonObject,
    ): Result {
        val columns = (winner.keys + loser.keys) - revision
        val merged = winner.toMutableMap<String, JsonElement>()
        var overlapped = false
        val grouped = groups.getValue(table)
        val units = grouped + columns.filter { column -> grouped.none { column in it } }.map { setOf(it) }
        units.forEach { unit ->
            val present = unit.filter { it in columns }

            // A column one copy does not carry was not changed by it.
            fun changed(side: JsonObject) = present.any { it in side && it in base && side[it] != base[it] }
            if (!changed(loser)) return@forEach
            if (changed(winner)) {
                if (present.any { winner[it] != loser[it] }) overlapped = true
            } else {
                present.forEach { column -> loser[column]?.let { merged[column] = it } }
            }
        }
        val time = listOfNotNull(winner.number(UPDATED_AT), loser.number(UPDATED_AT)).maxOrNull()
        val version = listOfNotNull(winner.number(VERSION), loser.number(VERSION)).maxOrNull()
        time?.let { merged[UPDATED_AT] = JsonPrimitive(it) }
        // One above both, so every device takes the merged row over either edit.
        version?.let { merged[VERSION] = JsonPrimitive(it + 1) }
        return Result(JsonObject(merged), overlapped)
    }

    private fun JsonObject.number(column: String): Long? = (this[column] as? JsonPrimitive)?.content?.toLongOrNull()
}
