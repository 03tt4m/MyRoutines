package it.matteopinna.myroutines.sync.calendar

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearch
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.PlaceSource
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.Place
import it.matteopinna.myroutines.database.PlaceAliases
import it.matteopinna.myroutines.database.placeRepository
import it.matteopinna.myroutines.sync.engine.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import java.util.Properties
import kotlin.test.Test

abstract class GooglePlaceImportFixture {
    protected val clock = TestClock(millis = NOW)
    protected var next = 0
    protected val ids = IdGenerator { "id-${next++}" }
    protected val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    protected val database =
        MyRoutinesDatabase(
            JdbcSqliteDriver(
                JdbcSqliteDriver.IN_MEMORY,
                Properties().apply { put("foreign_keys", "true") },
                MyRoutinesDatabase.Schema,
            ),
        )
    protected val places =
        placeRepository(database, DeviceIdentityFactory.outbox(database, ids, clock), ids, dispatchers, clock)
    protected val aliases = PlaceAliases(database, ids, dispatchers, clock)
    protected val asked = mutableListOf<String>()
    protected var hits = listOf(PlaceHit("Palestra Atlas", "Via Roma", "1", "60035", "Jesi", "AN", "Italia"))
    protected var failure: PlaceSearchResult? = null
    protected val search =
        object : PlaceSearch {
            override val available = true

            override suspend fun find(text: String): PlaceSearchResult {
                asked += text
                return failure ?: PlaceSearchResult.Found(hits, PlaceSource.GOOGLE)
            }
        }
    protected val import = GooglePlaceImport(database, places, aliases, search, clock)

    init {
        calendar("c", "FULL")
    }

    protected fun calendar(id: String, privacy: String) {
        val queries = database.googleCalendarQueries
        queries.insertCalendar(id, "$id@x", id, 0, "owner", 0, 1, 0, 1, 1)
        queries.setCalendarOptions(1, 0, 1, privacy, 1, id)
    }

    protected fun event(location: String, calendar: String = "c", end: Long = NOW + HOUR) {
        val id = "e-${next++}"
        database.googleCalendarQueries.insertEvent(
            id,
            calendar,
            id,
            null,
            "t",
            "",
            location,
            end - HOUR,
            end,
            null,
            null,
            null,
            1,
            null,
            0,
            1,
            null,
            null,
            1,
            1,
        )
    }

    protected suspend fun saved() = places.observeAllPlaces().first()

    protected suspend fun titles() = aliases.observeTitles().first()

    protected suspend fun waiting() = aliases.observeWaiting().first()

    protected companion object {
        const val NOW = 1_795_000_000_000
        const val HOUR = 3_600_000L
    }
}
