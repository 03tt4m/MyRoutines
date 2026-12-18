package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.database.Plan_review
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewKind
import it.matteopinna.myroutines.feature.calendar.domain.review.ReviewState
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

internal fun Plan_review.toDomain() =
    PlanReview(
        kind = ReviewKind.valueOf(kind),
        periodStart = LocalDate.parse(period_start),
        state = ReviewState.entries.firstOrNull { it.name == state } ?: ReviewState.DONE,
        rating = rating?.toInt(),
        note = note,
    )

@Serializable
internal data class PlanReviewPayload(
    val id: String,
    val kind: String,
    val periodStart: String,
    val state: String,
    val rating: Long?,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val version: Long,
)

internal fun Plan_review.toPayload() =
    PlanReviewPayload(id, kind, period_start, state, rating, note, created_at, updated_at, deleted_at, version)
