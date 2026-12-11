package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.time.MINUTES_PER_DAY
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.feature.calendar.data.Confirmation
import it.matteopinna.myroutines.feature.calendar.data.ConfirmedTask
import it.matteopinna.myroutines.feature.calendar.data.ownTask
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef

/** What the trips of [tasks], confirmed on the day shown, are worked out from; [removed] are no longer there. */
internal fun PlannerUiState.confirmation(tasks: List<Pair<String, Int>>, removed: Set<String>): Confirmation {
    val places =
        timeline.mapNotNull { item -> item.ownTask?.let { it to item.location } }.toMap() +
            ranked.mapNotNull { (scored, _) ->
                scored.candidate.placeTitle?.let { scored.candidate.id to it }
            }
    return Confirmation(
        day = day,
        timeline = timeline.filterNot { (it.ref as? ItemRef.Event)?.id in removed },
        tasks =
            tasks
                .mapNotNull { (id, minute) -> places[id]?.let { id to ConfirmedTask(minute, it) } }
                .toMap(),
        startPlaceId = situation.startPlaceId,
        kept = blocked + rest?.ranges().orEmpty(),
        nowMinute =
            if (day == today) {
                now.time.minuteOfDay()
            } else if (day < today) {
                MINUTES_PER_DAY
            } else {
                0
            },
    )
}
