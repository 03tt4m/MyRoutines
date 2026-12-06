package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.serialization.json.JsonPrimitive
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqliteTablesTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties())
    private val tables = SqliteTables(driver)

    init {
        tables.execute("CREATE TABLE parent (id TEXT NOT NULL PRIMARY KEY, name TEXT, note TEXT)")
        tables.execute(
            "CREATE TABLE child (id TEXT NOT NULL PRIMARY KEY, " +
                "parent_id TEXT NOT NULL REFERENCES parent(id), other_id TEXT REFERENCES parent(id))",
        )
        tables.execute("CREATE TABLE loose (value TEXT)")
        tables.execute("CREATE TABLE pair (a TEXT NOT NULL, b TEXT NOT NULL, PRIMARY KEY (a, b))")
    }

    private fun row(vararg values: Pair<String, String>) = values.associate { it.first to JsonPrimitive(it.second) }

    @Test
    fun onlyASingleColumnKeyIsAPrimaryKey() {
        assertEquals("id", tables.primaryKey("parent"))
        assertNull(tables.primaryKey("loose"))
        assertNull(tables.primaryKey("pair"))
    }

    @Test
    fun foreignKeysSayWhetherTheyAreRequired() {
        val keys = tables.relations.foreignKeys("child").associate { it.column to it.required }

        assertEquals(mapOf("parent_id" to true, "other_id" to false), keys)
    }

    @Test
    fun anOrphanRowIsReported() {
        tables.upsert("child", "id", row("id" to "c", "parent_id" to "missing"))

        assertEquals(mapOf("child -> parent" to 1), tables.relations.foreignKeyViolations())
        val (table, rowid) = tables.relations.orphans().single()
        assertEquals("c", tables.relations.keyOfRowid(table, "id", rowid))
    }

    @Test
    fun anUpsertChangesOnlyTheColumnsItReceives() {
        tables.upsert("parent", "id", row("id" to "p", "name" to "Primo", "note" to "resta"))

        // A column this version does not know is ignored; one it did not receive keeps its value.
        tables.upsert("parent", "id", row("id" to "p", "name" to "Secondo", "from_the_future" to "x"))

        val stored = tables.readRow("parent", "id", "p")!!
        assertEquals("Secondo", stored.getValue("name").content)
        assertEquals("resta", stored.getValue("note").content)
        assertTrue("from_the_future" !in stored)
    }
}
