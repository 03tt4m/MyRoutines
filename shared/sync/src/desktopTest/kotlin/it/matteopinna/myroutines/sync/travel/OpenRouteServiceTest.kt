package it.matteopinna.myroutines.sync.travel

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import it.matteopinna.myroutines.core.travel.TravelMode
import it.matteopinna.myroutines.core.travel.TravelResult
import it.matteopinna.myroutines.sync.auth.SessionStore
import it.matteopinna.myroutines.sync.auth.StoredSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OpenRouteServiceTest {
    private class MemoryStore : SessionStore {
        var session: StoredSession? = null

        override fun load() = session

        override fun save(session: StoredSession) {
            this.session = session
        }

        override fun clear() {
            session = null
        }
    }

    @Test
    fun twoAddressesBecomeMinutesAndTheKeyStaysInTheHeader() =
        runTest {
            val engine =
                MockEngine { request ->
                    assertEquals("k", request.headers[HttpHeaders.Authorization])
                    assertEquals(false, "api_key" in request.url.parameters.names())
                    if (request.url.encodedPath.startsWith("/pelias")) {
                        val label = request.url.parameters["text"]
                        respond(
                            """{"features":[{"geometry":{"coordinates":[9.1,39.2]},"properties":{"label":"$label"}}]}""",
                        )
                    } else {
                        respond("""{"features":[{"properties":{"summary":{"duration":601.0}}}]}""")
                    }
                }
            val service = OpenRouteService(HttpClient(engine), MemoryStore())
            assertEquals(TravelResult.NoKey, service.between("a", "b", TravelMode.CAR))
            service.setKey(" k ")
            assertEquals(TravelResult.Found(11, "a", "b"), service.between("a", "b", TravelMode.CAR))
            service.setKey("")
            assertEquals(false, service.hasKey())
        }

    @Test
    fun theKeyOfTheBuildIsUsedUntilOneIsTyped() {
        val service = OpenRouteService(HttpClient(MockEngine { respond("") }), MemoryStore(), "build")
        assertEquals(true, service.hasKey())
        assertEquals(true, service.hasBuiltInKey)
        service.setKey("mine")
        assertEquals(false, service.hasBuiltInKey)
    }

    @Test
    fun refusedAndEmptyAnswersAreTold() =
        runTest {
            val store = MemoryStore()
            val refused = OpenRouteService(HttpClient(MockEngine { respondError(HttpStatusCode.Forbidden) }), store)
            refused.setKey("k")
            assertEquals(TravelResult.Refused, refused.between("a", "b", TravelMode.FOOT))
            val empty = OpenRouteService(HttpClient(MockEngine { respond("""{"features":[]}""") }), store)
            assertEquals(TravelResult.AddressNotFound, empty.between("a", "b", TravelMode.BIKE))
            val broken = OpenRouteService(HttpClient(MockEngine { respond("<html>") }), store)
            assertEquals(TravelResult.Unavailable, broken.between("a", "b", TravelMode.CAR))
        }
}
