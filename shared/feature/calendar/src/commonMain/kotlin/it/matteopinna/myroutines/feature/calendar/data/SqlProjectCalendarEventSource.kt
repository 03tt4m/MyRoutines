package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.project.ProjectCalendarEvent
import it.matteopinna.myroutines.core.project.ProjectCalendarEventSource
import it.matteopinna.myroutines.feature.calendar.domain.EventRepository
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.domain.toItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

internal class SqlProjectCalendarEventSource(
    private val events: EventRepository,
    private val google: GoogleEventRepository,
) : ProjectCalendarEventSource {
    override fun observeBetween(from: LocalDate, to: LocalDate, zone: TimeZone): Flow<List<ProjectCalendarEvent>> {
        val internal =
            events.observeBetween(from, to).map { series ->
                series.flatMap { it.toItems(from, to, zone) }
            }
        return combine(internal, google.observeItems(from, to, zone)) { local, external ->
            (local + external)
                .mapNotNull { item ->
                    val reference = item.projectReference ?: return@mapNotNull null
                    if (item.ref !is ItemRef.Event && item.ref !is ItemRef.Google) return@mapNotNull null
                    ProjectCalendarEvent(
                        reference = reference,
                        title = item.title,
                        start = item.start,
                        end = item.end,
                        allDay = item.allDay,
                        recurring = item.recurring,
                    )
                }.sortedWith(compareBy({ it.start }, { it.title.lowercase() }))
        }
    }
}
