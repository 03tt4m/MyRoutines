package it.matteopinna.myroutines.sync.presentation

import it.matteopinna.myroutines.database.Google_copy_device
import it.matteopinna.myroutines.sync.calendar.CopyDevice
import it.matteopinna.myroutines.sync.calendar.CopyElection

private const val HOUR_MS = 60 * 60 * 1000L
private const val RETAIN_DEVICE_MS = 30L * 24 * HOUR_MS

/** The page as seen at [now]: available devices and which one is copying. */
internal fun copyState(
    choice: Choices,
    devices: List<Google_copy_device>,
    copies: Long,
    now: Long,
    thisDevice: String,
): CopyState {
    val timeoutMs = choice.timeoutHours * HOUR_MS
    val election = devices.map { CopyDevice(it.id, it.ready == 1L, it.seen_at, it.created_at, it.excluded == 1L) }
    val copier = CopyElection.copier(election, now, timeoutMs)
    val ordered =
        devices
            .filter { now - it.seen_at <= RETAIN_DEVICE_MS || it.excluded == 1L }
            .sortedWith(compareBy({ it.created_at }, { it.id }))
    return CopyState(
        calendarId = choice.calendar,
        taskCalendarId = choice.taskCalendar,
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
                    excluded = it.excluded == 1L,
                    tasksReady = it.tasks_ready == 1L,
                )
            },
    )
}
