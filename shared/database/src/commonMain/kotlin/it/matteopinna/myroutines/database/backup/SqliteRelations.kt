package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.SqlDriver

/** Foreign keys of any table, read and followed through the raw driver. */
internal class SqliteRelations(
    private val driver: SqlDriver,
) {
    /** Rows pointing at a missing parent, as "child -> parent" with how many rows are affected. */
    fun foreignKeyViolations(): Map<String, Int> =
        driver
            .queryRows("PRAGMA foreign_key_check") { "${it.getString(0)} -> ${it.getString(2)}" }
            .groupingBy { it }
            .eachCount()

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
            "SELECT ${SqliteTables.quote(
                key,
            )} FROM ${SqliteTables.quote(table)} WHERE ${SqliteTables.quote(column)} = ?",
            1,
            { bindString(0, value) },
        ) {
            it.getString(0)!!
        }

    fun deleteWhere(table: String, column: String, value: String) {
        driver.execute(null, "DELETE FROM ${SqliteTables.quote(table)} WHERE ${SqliteTables.quote(column)} = ?", 1) {
            bindString(0, value)
        }
    }

    /** Empties [column] where it equals [value], leaving the rest of the row (and its version) untouched. */
    fun clearWhere(table: String, column: String, value: String) {
        driver.execute(
            null,
            "UPDATE ${SqliteTables.quote(
                table,
            )} SET ${SqliteTables.quote(column)} = NULL WHERE ${SqliteTables.quote(column)} = ?",
            1,
        ) {
            bindString(0, value)
        }
    }

    /** Child rows whose parent is missing, as table to primary-key values. */
    fun orphans(): List<Pair<String, Long>> =
        driver.queryRows("PRAGMA foreign_key_check") { it.getString(0)!! to (it.getLong(1) ?: -1L) }

    fun keyOfRowid(table: String, key: String, rowid: Long): String? =
        driver
            .queryRows("SELECT ${SqliteTables.quote(key)} FROM ${SqliteTables.quote(table)} WHERE rowid = ?", 1, {
                bindLong(0, rowid)
            }) {
                it.getString(0)
            }.singleOrNull()
}
