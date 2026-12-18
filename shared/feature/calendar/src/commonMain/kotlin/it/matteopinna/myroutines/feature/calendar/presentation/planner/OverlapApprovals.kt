package it.matteopinna.myroutines.feature.calendar.presentation.planner

import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.calendar.data.ApprovedOverlaps
import it.matteopinna.myroutines.feature.calendar.data.TripNotice
import it.matteopinna.myroutines.feature.calendar.data.notApproved
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_overlap_approved
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** The overlaps the user approved: hides their warnings and lets the user take the approval back. */
internal class OverlapApprovals(
    private val approved: ApprovedOverlaps?,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val zones: ZoneProvider,
) {
    /** [alerts] without the approved ones. */
    fun <T> hiding(alerts: Flow<T>, filter: (T, Set<String>) -> T): Flow<T> =
        combine(alerts, approved?.observe() ?: flowOf(emptySet()), filter)

    fun hide(day: LocalDate, notices: List<TripNotice>, approved: Set<String>): List<TripNotice> =
        notices.notApproved(day, approved)

    fun approve(day: LocalDate, notice: TripNotice) {
        val repository = approved ?: return
        val key = ApprovedOverlaps.keyOf(day, notice.alert)
        scope.launch {
            repository.approve(key, clock.today(zones.current()))
            queue.send(
                UserMessage(Res.string.planner_overlap_approved, undo = { scope.launch { repository.restore(key) } }),
            )
        }
    }
}
