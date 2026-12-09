package it.matteopinna.myroutines.feature.calendar.domain.planner

/** A task with a place that is close to where the user will be, so it is worth doing while there. */
data class NearbyTask(
    val candidate: Candidate,
    val placeId: String,
    /** Minutes from where the user is; 0 at the same place. */
    val minutes: Int,
)

const val NEARBY_RADIUS_MINUTES = 20

/**
 * The tasks worth doing near [hereId]: at the same place, or at most [radius] minutes away and closer than
 * going home ([homeId]) would be. The nearest first. Places with no known time are left out.
 */
fun nearbyTasks(
    candidates: List<Candidate>,
    hereId: String,
    homeId: String?,
    radius: Int = NEARBY_RADIUS_MINUTES,
    minutes: (from: String, to: String) -> Int?,
): List<NearbyTask> =
    candidates
        .mapNotNull { candidate ->
            val place = candidate.placeId ?: return@mapNotNull null
            if (place == homeId && hereId != homeId) return@mapNotNull null
            val away = if (place == hereId) 0 else minutes(hereId, place) ?: return@mapNotNull null
            val fromHome = if (homeId == null || place == hereId) null else minutes(homeId, place)
            val closer = fromHome == null || away < fromHome
            if (away <= radius && closer) NearbyTask(candidate, place, away) else null
        }.sortedBy { it.minutes }
