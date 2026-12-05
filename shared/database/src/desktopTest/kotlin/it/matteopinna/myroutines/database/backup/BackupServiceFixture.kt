package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.UuidV7Generator
import it.matteopinna.myroutines.database.DeviceIdentity
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.di.createDesktopDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
abstract class BackupServiceFixture {
    internal val directory = Files.createTempDirectory("backups").toFile()

    internal val clock = FakeClock(1_700_000_000_000)

    internal val driver: SqlDriver = createDesktopDriver(JdbcSqliteDriver.IN_MEMORY)

    internal val database = MyRoutinesDatabase(driver)

    internal val store = FileBackupStore(directory)

    internal fun service(scope: TestScope): BackupService {
        val dispatcher = StandardTestDispatcher(scope.testScheduler)
        return BackupService(
            database = database,
            driver = driver,
            store = store,
            scratchDrivers = { JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY) },
            deviceIdentity = DeviceIdentity(database, UuidV7Generator(clock), clock),
            dispatchers = AppDispatchers(dispatcher, dispatcher, dispatcher),
            clock = clock,
        )
    }

    @AfterTest
    fun cleanUp() {
        directory.deleteRecursively()
    }

    internal fun seed() {
        database.inboxItemQueries.insert("i1", "Comprare il latte; \"intero\"", "QUICK_CAPTURE", 1, 1)
        database.inboxItemQueries.insert("i2", "Chiamare Anna", "QUICK_CAPTURE", 2, 2)
        database.appSettingQueries.upsert("appearance.theme_mode", "DARK", 1)
    }

    internal fun inboxTexts(): List<String> =
        database.inboxItemQueries
            .selectOpen()
            .executeAsList()
            .map { it.raw_text }
            .sorted()

    internal fun rejection(result: BackupInspection): RejectReason = assertIs<BackupInspection.Rejected>(result).reason

    internal fun primitive(value: Any?) =
        when (value) {
            null -> kotlinx.serialization.json.JsonNull
            is Long -> kotlinx.serialization.json.JsonPrimitive(value)
            else -> kotlinx.serialization.json.JsonPrimitive(value.toString())
        }

    internal class FakeClock(
        private var millis: Long,
    ) : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
    }
}
