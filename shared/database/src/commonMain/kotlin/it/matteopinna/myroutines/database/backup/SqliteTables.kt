package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver
import kotlinx.serialization.json.JsonPrimitive

/**
 * Reads and writes any table through the raw driver, without generated queries. This is what lets
 * backups cover tables added by later steps (goals, analytics...) with no change here.
 */
internal class SqliteTables(
    private val driver: SqlDriver,
) {
    fun userVersion(): Long = driver.queryRows("PRAGMA user_version") { it.getLong(0) ?: 0 }.single()

    fun setUserVersion(version: Long) {
        driver.execute(null, "PRAGMA user_version = $version", 0)
    }

    /** Every table, index and trigger, in creation order, without SQLite and Android internals. */
    fun schemaObjects(): List<SchemaObject> =
        driver.queryRows(
            "SELECT type, name, sql FROM sqlite_master WHERE sql IS NOT NULL " +
                "AND name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' ORDER BY rowid",
        ) { SchemaObject(it.getString(0)!!, it.getString(1)!!, it.getString(2)!!) }

    /** Tables whose rows belong in a backup: everything except the device identity and the sync queue. */
    fun dataTables(): List<String> =
        schemaObjects().filter { it.type == "table" && it.name !in LOCAL_ONLY_TABLES }.map { it.name }

    /** Column name to declared type, in table order. */
    fun columns(table: String): Map<String, String> =
        driver
            .queryRows("SELECT name, type FROM pragma_table_info(?)", 1, { bindString(0, table) }) {
                it.getString(0)!! to it.getString(1).orEmpty().uppercase()
            }.toMap()

    fun read(table: String): TableData {
        val columns = columns(table).keys.toList()
        val selection = columns.joinToString { "typeof(${quote(it)}), ${quote(it)}" }
        val rows =
            driver.queryRows("SELECT $selection FROM ${quote(table)} ORDER BY rowid") { cursor ->
                columns.indices.map { readValue(cursor, it * 2) }
            }
        return TableData(table, columns, rows)
    }

    fun count(table: String): Long =
        driver
            .queryRows("SELECT count(*) FROM ${quote(table)}") {
                it.getLong(0) ?: 0
            }.single()

    fun execute(sql: String) {
        driver.execute(null, sql, 0)
    }

    /**
     * Replaces every data table with [tables]. Call it inside a transaction: foreign keys are checked
     * at commit, so rows can arrive in any order, and a failure leaves the old data untouched.
     */
    fun replaceAll(tables: List<TableData>) {
        execute("PRAGMA defer_foreign_keys = ON")
        dataTables().forEach { execute("DELETE FROM ${quote(it)}") }
        tables.forEach(::insert)
    }

    fun insert(table: TableData) {
        if (table.rows.isEmpty()) return
        val types = columns(table.name)
        val declared = table.columns.map { types[it] ?: throw BackupFormatException("${table.name}.$it") }
        val sql =
            "INSERT INTO ${quote(table.name)} (${table.columns.joinToString { quote(it) }}) " +
                "VALUES (${table.columns.joinToString { "?" }})"
        table.rows.forEach { row ->
            if (row.size != table.columns.size) throw BackupFormatException(table.name)
            driver.execute(sql.hashCode(), sql, row.size) {
                row.forEachIndexed { index, value -> bindValue(index, value, declared[index]) }
            }
        }
    }

    /** Rows pointing at a missing parent, as "child -> parent" with how many rows are affected. */
    fun foreignKeyViolations(): Map<String, Int> =
        driver
            .queryRows("PRAGMA foreign_key_check") { "${it.getString(0)} -> ${it.getString(2)}" }
            .groupingBy { it }
            .eachCount()

    /** The single primary-key column of [table], or null for composite or missing keys. */
    fun primaryKey(table: String): String? =
        driver
            .queryRows("SELECT name FROM pragma_table_info(?) WHERE pk > 0", 1, {
                bindString(0, table)
            }) { it.getString(0)!! }
            .singleOrNull()

    /** One row as column to value, or null when absent. */
    fun readRow(table: String, key: String, id: String): Map<String, JsonPrimitive>? {
        val columns = columns(table).keys.toList()
        val selection = columns.joinToString { "typeof(${quote(it)}), ${quote(it)}" }
        return driver
            .queryRows(
                "SELECT $selection FROM ${quote(table)} WHERE ${quote(key)} = ?",
                1,
                { bindString(0, id) },
            ) { cursor -> columns.indices.associate { columns[it] to readValue(cursor, it * 2) } }
            .singleOrNull()
    }

    /** Inserts or updates one row by [key]; columns unknown to this schema are ignored. */
    fun upsert(table: String, key: String, row: Map<String, JsonPrimitive>) {
        val types = columns(table)
        val known = row.filterKeys { it in types }
        require(key in known) { "$table: missing $key" }
        val names = known.keys.toList()
        val updates = names.filter { it != key }
        val conflict =
            if (updates.isEmpty()) {
                "DO NOTHING"
            } else {
                "DO UPDATE SET " + updates.joinToString { "${quote(it)} = excluded.${quote(it)}" }
            }
        val sql =
            "INSERT INTO ${quote(
                table,
            )} (${names.joinToString { quote(it) }}) VALUES (${names.joinToString { "?" }}) " +
                "ON CONFLICT(${quote(key)}) $conflict"
        driver.execute(null, sql, names.size) {
            names.forEachIndexed { index, name -> bindValue(index, known.getValue(name), types.getValue(name)) }
        }
    }

    fun delete(table: String, key: String, id: String) {
        driver.execute(null, "DELETE FROM ${quote(table)} WHERE ${quote(key)} = ?", 1) { bindString(0, id) }
    }

    /** The foreign keys declared by [table]: its column, the parent table and whether the column is NOT NULL. */
    fun foreignKeys(table: String): List<ForeignKey> {
        val required =
            driver
                .queryRows(
                    "SELECT name FROM pragma_table_info(?) WHERE \"notnull\" = 1",
                    1,
                    { bindString(0, table) },
                ) {
                    it.getString(0)!!
                }.toSet()
        return driver.queryRows(
            "SELECT \"from\", \"table\" FROM pragma_foreign_key_list(?)",
            1,
            { bindString(0, table) },
        ) {
            val column = it.getString(0)!!
            ForeignKey(table, column, it.getString(1)!!, column in required)
        }
    }

    /** Values of [key] for the rows of [table] whose [column] equals [value]. */
    fun keysWhere(table: String, key: String, column: String, value: String): List<String> =
        driver.queryRows(
            "SELECT ${quote(key)} FROM ${quote(table)} WHERE ${quote(column)} = ?",
            1,
            { bindString(0, value) },
        ) {
            it.getString(0)!!
        }

    fun deleteWhere(table: String, column: String, value: String) {
        driver.execute(null, "DELETE FROM ${quote(table)} WHERE ${quote(column)} = ?", 1) { bindString(0, value) }
    }

    /** Empties [column] where it equals [value], leaving the rest of the row (and its version) untouched. */
    fun clearWhere(table: String, column: String, value: String) {
        driver.execute(null, "UPDATE ${quote(table)} SET ${quote(column)} = NULL WHERE ${quote(column)} = ?", 1) {
            bindString(0, value)
        }
    }

    /** Child rows whose parent is missing, as table to primary-key values. */
    fun orphans(): List<Pair<String, Long>> =
        driver.queryRows("PRAGMA foreign_key_check") { it.getString(0)!! to (it.getLong(1) ?: -1L) }

    fun keyOfRowid(table: String, key: String, rowid: Long): String? =
        driver
            .queryRows("SELECT ${quote(key)} FROM ${quote(table)} WHERE rowid = ?", 1, { bindLong(0, rowid) }) {
                it.getString(0)
            }.singleOrNull()

    companion object {
        /**
         * Device-local tables: the identity must stay unique, the queue and sync progress belong to this device,
         * the Google Calendar cache is downloaded again from Google (ADR 0008).
         */
        val LOCAL_ONLY_TABLES =
            setOf(
                "sync_outbox",
                "device_info",
                "sync_state",
                "sync_conflict",
                "google_calendar",
                "google_event",
                "google_event_import",
            )

        fun quote(identifier: String): String = "\"" + identifier.replace("\"", "\"\"") + "\""
    }
}
