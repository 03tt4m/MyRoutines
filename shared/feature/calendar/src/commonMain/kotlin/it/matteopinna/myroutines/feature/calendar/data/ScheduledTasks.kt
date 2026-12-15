package it.matteopinna.myroutines.feature.calendar.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.feature.calendar.domain.HardDeadline
import it.matteopinna.myroutines.feature.calendar.domain.ScheduledTask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

private const val QUICK_MINUTES = 5
private const val NORMAL_MINUTES = 15

internal fun MyRoutinesDatabase.observeScheduledTasks(dispatchers: AppDispatchers): Flow<List<ScheduledTask>> =
    combine(
        taskQueries.selectScheduledOpen().asFlow().mapToList(dispatchers.io),
        placeQueries.selectAll().asFlow().mapToList(dispatchers.io),
        movementQueries.selectAll().asFlow().mapToList(dispatchers.io),
    ) { rows, places, movements ->
        val known = KnownPlaces(places, movements)
        rows.map {
            val usual = if (it.size == "QUICK") QUICK_MINUTES else NORMAL_MINUTES
            ScheduledTask(
                id = it.id,
                title = it.title,
                day = LocalDate.parse(requireNotNull(it.planned_date)),
                minute = it.planned_minute?.toInt(),
                length = it.minutes?.toInt() ?: usual,
                deadline =
                    it.due_date?.takeIf { _ -> it.hard_deadline != 0L }?.let { due ->
                        HardDeadline(LocalDate.parse(due), it.due_minute?.toInt())
                    },
                spots = known.spots(it.place_id),
                skipsWhenMissed = it.skips_when_missed,
            )
        }
    }
