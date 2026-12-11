package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Task_recurrence
import kotlinx.serialization.Serializable

/** What undoing a change to a series puts back. */
@Serializable
internal data class KeptOccurrence(
    val id: String,
    val fields: String,
    val base: String,
    val due: String?,
    val planned: String?,
    val occurrence: String?,
)

@Serializable
internal data class KeptSeries(
    val id: String,
    val start: String,
    val days: Long,
    val next: String?,
    val until: String?,
    val occurrences: List<KeptOccurrence>,
) {
    companion object {
        fun of(row: Task_recurrence, occurrences: List<KeptOccurrence>) =
            KeptSeries(row.id, row.start_date, row.days, row.next_date, row.until_date, occurrences)
    }
}
