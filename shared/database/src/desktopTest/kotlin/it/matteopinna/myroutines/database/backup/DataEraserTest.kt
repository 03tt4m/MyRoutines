package it.matteopinna.myroutines.database.backup

import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class DataEraserTest : BackupServiceFixture() {
    @Test
    fun emptiesTheDataButKeepsTheChoicesOfTheDevice() =
        runTest {
            seed()
            database.appSettingQueries.upsert("home.start_page", "TASKS", 1)
            val dispatcher = StandardTestDispatcher(testScheduler)
            val eraser = DataEraser(database, driver, AppDispatchers(dispatcher, dispatcher, dispatcher))

            eraser.erase()
            eraser.erase()

            assertEquals(emptyList(), inboxTexts())
            assertEquals("DARK", database.appSettingQueries.selectValue("appearance.theme_mode").executeAsOne())
            assertNull(database.appSettingQueries.selectValue("home.start_page").executeAsOneOrNull())
        }
}
