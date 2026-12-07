package it.matteopinna.myroutines.sync.engine

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.sync.RemoteChange
import it.matteopinna.myroutines.database.sync.SyncRow
import it.matteopinna.myroutines.sync.auth.Account
import it.matteopinna.myroutines.sync.auth.SessionTokens
import it.matteopinna.myroutines.sync.auth.authTimeOf
import it.matteopinna.myroutines.sync.config.DeviceDescription
import it.matteopinna.myroutines.sync.remote.CloudCursor
import it.matteopinna.myroutines.sync.remote.CloudDevice
import it.matteopinna.myroutines.sync.remote.CloudException
import it.matteopinna.myroutines.sync.remote.CloudPage
import it.matteopinna.myroutines.sync.remote.CloudStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Properties
import kotlin.io.encoding.Base64
import kotlin.time.Clock
import kotlin.time.Instant

/** A clock the test moves by hand, so "newer" and "older" are explicit. */
class TestClock(
    var millis: Long = 1_000_000,
) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
}

/** Firestore in memory: every commit gets a later server time, queries follow (syncedAt, name). */
class FakeCloud : CloudStore {
    private data class Stored(
        val change: RemoteChange,
        val syncedAt: Long,
        val name: String,
    )

    private val documents = linkedMapOf<String, Stored>()
    private var serverTime = 0L
    var writes = 0
        private set
    val devices = mutableMapOf<String, CloudDevice>()

    /** Sessions the rules refuse (ADR 0026): a request signed in with one of them is denied, as Firestore would. */
    val revoked = mutableSetOf<Long>()

    private fun check(token: String) {
        if (authTimeOf(token) in revoked) throw CloudException.AccessDenied("PERMISSION_DENIED")
    }

    override suspend fun push(uid: String, token: String, deviceId: String, schema: Long, rows: List<SyncRow>) {
        check(token)
        serverTime++
        rows.forEach { row ->
            val name = "${row.table}~${row.id}"
            documents[name] = Stored(RemoteChange(row, deviceId), serverTime, name)
        }
        writes += rows.size
    }

    override suspend fun pull(uid: String, token: String, after: CloudCursor?, limit: Int): CloudPage {
        check(token)
        val ordered = documents.values.sortedWith(compareBy({ it.syncedAt }, { it.name }))
        val start =
            if (after == null) {
                ordered
            } else {
                ordered.filter { (it.syncedAt to it.name) > (after.time.toLong() to after.name) }
            }
        val page = start.take(limit)
        return CloudPage(
            page.map { it.change },
            page.lastOrNull()?.let { CloudCursor(it.syncedAt.toString(), it.name) },
        )
    }

    override suspend fun delete(uid: String, token: String, rows: List<SyncRow>) {
        check(token)
        rows.forEach { documents.remove("${it.table}~${it.id}") }
    }

    override suspend fun registerDevice(uid: String, token: String, device: CloudDevice) {
        check(token)
        devices[device.id] = device
    }

    override suspend fun devices(uid: String, token: String): List<CloudDevice> {
        check(token)
        return devices.values.toList()
    }

    override suspend fun removeDevice(uid: String, token: String, deviceId: String) {
        check(token)
        devices.remove(deviceId)
    }

    override suspend fun revokeDevice(uid: String, token: String, device: CloudDevice, session: Long, at: Long) {
        check(token)
        revoked += session
        devices.remove(device.id)
    }

    fun row(table: String, id: String): SyncRow? = documents["$table~$id"]?.change?.row

    private operator fun Pair<Long, String>.compareTo(other: Pair<Long, String>): Int =
        compareValuesBy(this, other, { it.first }, { it.second })
}

/** An ID token shaped like Firebase's, with the claim the sync reads; the signature is not checked here. */
fun fakeIdToken(authTime: Long?): String {
    val payload = if (authTime == null) "{}" else "{\"auth_time\":$authTime}"
    return "e30." + Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(payload.encodeToByteArray()) + ".sig"
}

class FakeTokens(
    uid: String = "user-1",
    /** The sign-in this device runs on; null gives a token without the claim, as an unreadable one would. */
    private val session: Long? = null,
) : SessionTokens {
    override val account: StateFlow<Account?> = MutableStateFlow(Account(uid, "matteo@example.com"))

    override suspend fun idToken(): String = if (session == null) "token" else fakeIdToken(session)
}

/** One installation: its own database, device ID and engine, sharing [cloud] and [clock] with the others. */
class SyncTestDevice(
    name: String,
    cloud: CloudStore,
    val clock: TestClock,
    tokens: SessionTokens = FakeTokens(),
) {
    private val driver =
        JdbcSqliteDriver(
            JdbcSqliteDriver.IN_MEMORY,
            Properties().apply {
                put("foreign_keys", "true")
            },
            MyRoutinesDatabase.Schema,
        )
    val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "$name-${++counter}" }
    val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    val rows = DeviceIdentityFactory.syncRows(database, driver, ids, clock, dispatchers, setOf("home.start_page"))
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    val deviceDescription = DeviceDescription(name, "Test")
    val engine = SyncEngine(rows, tokens, cloud, deviceDescription, dispatchers, clock)
    val trash = DeviceIdentityFactory.trash(database, driver, ids, clock, dispatchers)

    fun createProject(id: String, name: String, record: Boolean = true) {
        val now = clock.millis
        database.projectQueries.insert(id, name, "", "", "ACTIVE", 0, null, null, null, 0, 0, now, now)
        if (record) recordProject(id)
    }

    fun renameProject(id: String, name: String) {
        driver.execute(
            null,
            "UPDATE project SET name = ?, updated_at = ?, version = version + 1 WHERE id = ?",
            3,
        ) {
            bindString(0, name)
            bindLong(1, clock.millis)
            bindString(2, id)
        }
        recordProject(id)
    }

    fun deleteProject(id: String) {
        driver.execute(
            null,
            "UPDATE project SET deleted_at = ?, updated_at = ?, version = version + 1 WHERE id = ?",
            3,
        ) {
            bindLong(0, clock.millis)
            bindLong(1, clock.millis)
            bindString(2, id)
        }
        recordProject(id)
    }

    fun projectName(id: String): String? =
        database.projectQueries
            .selectById(id)
            .executeAsOneOrNull()
            ?.name

    fun pending(): Long = rows.pendingCount()

    private fun recordProject(id: String) {
        val row = database.projectQueries.selectById(id).executeAsOne()
        outbox.record("project", id, row.version, SyncOperation.UPSERT, "{}")
    }
}
