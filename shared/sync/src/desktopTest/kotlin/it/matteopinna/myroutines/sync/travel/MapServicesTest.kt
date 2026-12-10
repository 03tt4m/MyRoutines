package it.matteopinna.myroutines.sync.travel

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import it.matteopinna.myroutines.core.travel.PlaceHit
import it.matteopinna.myroutines.core.travel.PlaceSearchResult
import it.matteopinna.myroutines.core.travel.PlaceSource
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.auth.StoredSession
import it.matteopinna.myroutines.sync.config.SyncConfig
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MapServicesTest {
    private object NoStore : SessionStore {
        override fun load(): StoredSession? = null

        override fun save(session: StoredSession) = Unit

        override fun clear() = Unit
    }

    private val config = SyncConfig("", "", "", "", "", travelKey = "o", mapsKey = "g")

    @Test
    fun googleAnswersWithTheKeyInTheHeaderAndOnlyTheNeededFields() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals("g", request.headers["X-Goog-Api-Key"])
                    assertEquals(false, "key" in request.url.parameters.names())
                    if (request.url.host == "places.googleapis.com") {
                        assertEquals("places.displayName,places.addressComponents", request.headers["X-Goog-FieldMask"])
                        respond(
                            """{"places":[{"displayName":{"text":"Calliope"},"addressComponents":[
                            {"longText":"24","types":["street_number"]},{"longText":"Via Roma","types":["route"]},
                            {"longText":"Jesi","types":["administrative_area_level_3"]},
                            {"longText":"60035","types":["postal_code"]},
                            {"shortText":"AN","longText":"Ancona","types":["administrative_area_level_2"]}]}]}""",
                        )
                    } else {
                        respond("""{"routes":[{"duration":"601s"}]}""")
                    }
                }
            val maps = MapServices(HttpClient(engine), NoStore, config)
            val hit = PlaceHit("Calliope", "Via Roma", "24", "60035", "Jesi", "AN")
            assertEquals(PlaceSearchResult.Found(listOf(hit), PlaceSource.GOOGLE), maps.find("calliope"))
            assertEquals(TravelResult.Found(11, "a", "b"), maps.between("a", "b", TravelMode.CAR))
        }

    @Test
    fun openStreetMapTakesOverWhenGoogleRefuses() =
        runTest {
            val engine =
                MockEngine { request ->
                    if (request.url.host.endsWith("googleapis.com")) {
                        respondError(HttpStatusCode.TooManyRequests)
                    } else {
                        respond("""{"features":[{"properties":{"name":"Via Roma","locality":"Jesi"}}]}""")
                    }
                }
            val found = MapServices(HttpClient(engine), NoStore, config).find("via roma")
            assertEquals(PlaceSource.OPENSTREETMAP, (found as PlaceSearchResult.Found).source)
            assertEquals("Jesi", found.hits.single().town)
        }
}
