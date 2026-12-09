package it.matteopinna.myroutines.core.calendar

import it.matteopinna.myroutines.core.storage.KeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GoogleColorLabelsTest {
    private class Memory : KeyValueStore {
        private val values = MutableStateFlow<Map<String, String>>(emptyMap())

        override fun observe(key: String): Flow<String?> = values.map { it[key] }

        override suspend fun put(key: String, value: String) {
            values.value = values.value + (key to value)
        }
    }

    @Test
    fun everyColorStartsWithoutLabelOrCategory() =
        runTest {
            val labels = GoogleColorLabels(Memory()).current()
            assertEquals(11, labels.size)
            assertEquals("", labels.getValue("11").label)
            assertNull(labels.getValue("11").categoryId)
        }

    @Test
    fun labelIsTrimmedAndCategoryCanBeCleared() =
        runTest {
            val labels = GoogleColorLabels(Memory())
            labels.setLabel("4", "  Palestra ")
            labels.setCategory("4", "cat-sport")
            assertEquals("Palestra", labels.current().getValue("4").label)
            assertEquals("cat-sport", labels.categoryOf("4"))
            labels.setCategory("4", null)
            assertNull(labels.categoryOf("4"))
        }

    @Test
    fun aCategoryTakesTheFirstColorInPaletteOrder() =
        runTest {
            val labels = GoogleColorLabels(Memory())
            labels.setCategory("1", "cat-a")
            labels.setCategory("11", "cat-a")
            // Pomodoro (11) comes before Lavanda (1) in Google's order.
            assertEquals("11", labels.colorOf(listOf("cat-a")))
            assertNull(labels.colorOf(listOf("cat-b")))
            assertNull(labels.colorOf(emptyList()))
        }
}
