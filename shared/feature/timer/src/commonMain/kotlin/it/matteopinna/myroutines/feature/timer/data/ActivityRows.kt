package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.AttributionTarget
import it.matteopinna.myroutines.core.ledger.EntryDetails
import it.matteopinna.myroutines.database.Activity_attribution
import it.matteopinna.myroutines.database.Activity_entry
import it.matteopinna.myroutines.database.SelectBetween
import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.ActivitySource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

internal fun SelectBetween.toDomain(links: List<Activity_attribution>) =
    Activity(
        id = id,
        source = ActivitySource.fromStorage(source),
        title = title,
        taskId = task_id,
        startedAt = Instant.fromEpochMilliseconds(started_at),
        endedAt = Instant.fromEpochMilliseconds(ended_at),
        duration = duration_ms.milliseconds,
        pause = pause_ms.milliseconds,
        outcome = ActivityOutcome.fromStorage(outcome),
        notes = notes,
        corrected = corrections > 0,
        interruptions = interruptions.toInt(),
        details = EntryDetails(quantity, quantity_unit, quality?.toInt(), energy?.toInt()),
        attributions = links.mapNotNull { it.toDomain() },
    )

internal fun Activity_entry.toDomain(links: List<Activity_attribution>) =
    Activity(
        id = id,
        source = ActivitySource.fromStorage(source),
        title = title,
        taskId = task_id,
        startedAt = Instant.fromEpochMilliseconds(started_at),
        endedAt = Instant.fromEpochMilliseconds(ended_at),
        duration = duration_ms.milliseconds,
        pause = pause_ms.milliseconds,
        outcome = ActivityOutcome.fromStorage(outcome),
        notes = notes,
        corrected = false,
        interruptions = interruptions.toInt(),
        details = EntryDetails(quantity, quantity_unit, quality?.toInt(), energy?.toInt()),
        attributions = links.mapNotNull { it.toDomain() },
    )

/** Null for a target type this version does not know. */
private fun Activity_attribution.toDomain(): Attribution? =
    AttributionTarget.entries
        .firstOrNull { it.name == target_type }
        ?.let { Attribution(it, target_id, weight.toInt()) }
