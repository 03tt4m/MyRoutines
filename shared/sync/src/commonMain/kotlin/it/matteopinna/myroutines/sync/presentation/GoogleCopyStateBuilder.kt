package it.matteopinna.myroutines.sync.presentation

import it.matteopinna.myroutines.database.Google_copy_device
import it.matteopinna.myroutines.sync.calendar.CopyDevice
import it.matteopinna.myroutines.sync.calendar.CopyElection
import kotlinx.coroutines.flow.map

private const val HOUR_MS = 60 * 60 * 1000L

/** The page as seen at [now]: devices in their order of precedence and which one is copying. */
internal fun copyState(
    choice: Choices,
    devices: List<Google_copy_device>,
    copies: Long,
    now: Long,
    thisDevice: String,
): CopyState {
    val timeoutMs = choice.timeoutHours * HOUR_MS
    val election = devices.map { CopyDevice(it.id, it.ready == 1L, it.seen_at, it.created_at) }
    val copier = CopyElection.copier(choice.order, election, now, timeoutMs)
    val byId = devices.associateBy { it.id }
    val ordered =
        choice.order.mapNotNull { byId[it] } +
            devices.filter { it.id !in choice.order }.sortedBy { it.created_at }
    return CopyState(
        calendarId = choice.calendar,
        blocks = choice.blocks,
        routines = choice.routines,
        travelCalendarId = choice.travelCalendar,
        travelColorId = choice.travelColor,
        categories = choice.categories,
        projects = choice.projects,
        categoryRules = choice.rules.categories,
        projectRules = choice.rules.projects,
        timeoutHours = choice.timeoutHours,
        cleaning = choice.cleanup,
        copies = copies,
        devices =
            ordered.map {
                CopyDeviceRow(
                    id = it.id,
                    name = it.name,
                    platform = it.platform,
                    isThis = it.id == thisDevice,
                    ready = it.ready == 1L,
                    seenAt = it.seen_at,
                    copying = it.id == copier,
                    late = now - it.seen_at > timeoutMs,
                )
            },
    )
}
