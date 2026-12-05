package it.matteopinna.myroutines.feature.timer.domain

import it.matteopinna.myroutines.core.ledger.AttributionTarget
import kotlinx.coroutines.flow.Flow

/** Something an activity can count for, with the name to show. */
data class AttributionOption(
    val type: AttributionTarget,
    val id: String,
    val title: String,
)

interface AttributionOptions {
    /** Open tasks, projects, routines and goals. */
    fun observe(): Flow<List<AttributionOption>>
}
