package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HiddenGoogleEventsTest : SqlGoogleEventRepositoryFixture() {
    private val store =
        object : KeyValueStore {
            private val values = MutableStateFlow<Map<String, String>>(emptyMap())

            override fun observe(key: String): Flow<String?> = values.map { it[key] }

            override suspend fun put(key: String, value: String) {
                values.value = values.value + (key to value)
            }
        }

    @Test
    fun eventRemovedFromTheAppOnlyDisappearsHereAndCanComeBack() =
        runTest {
            val here =
                SqlGoogleEventRepository(database, ids, clock, SystemZoneProvider, dispatchers, store) {
                    "Occupato" to "(senza titolo)"
                }
            calendar("work")
            remote("a", "work", "Riunione", at(9), at(10))
            remote("b", "work", "Cena", at(20), at(21))

            here.setHidden("a", true)
            val shown = here.observeItems(day, day, rome).first().map { it.title }
            here.setHidden("a", false)

            assertEquals(listOf("Cena"), shown)
            assertEquals(2, here.observeItems(day, day, rome).first().size)
        }
}
