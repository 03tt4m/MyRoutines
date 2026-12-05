package it.matteopinna.myroutines.feature.tasks.data

/** A new occurrence and the one it was copied from, whose reminders it takes after the transaction. */
data class CreatedOccurrence(
    val id: String,
    val templateId: String,
)
