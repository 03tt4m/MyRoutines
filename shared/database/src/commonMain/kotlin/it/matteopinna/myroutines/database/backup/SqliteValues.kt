package it.matteopinna.myroutines.database.backup

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.io.encoding.Base64

/** A stored value as JSON, by the type SQLite reports for it; blobs travel as Base64. */
internal fun readValue(cursor: SqlCursor, typeIndex: Int): JsonPrimitive {
    val valueIndex = typeIndex + 1
    return when (cursor.getString(typeIndex)) {
        "integer" -> JsonPrimitive(cursor.getLong(valueIndex))
        "real" -> JsonPrimitive(cursor.getDouble(valueIndex))
        "text" -> JsonPrimitive(cursor.getString(valueIndex))
        "blob" -> JsonPrimitive(cursor.getBytes(valueIndex)?.let { Base64.encode(it) })
        else -> JsonNull
    }
}

/** Binds a JSON value the way the column declares it. */
internal fun SqlPreparedStatement.bindValue(index: Int, value: JsonPrimitive, declaredType: String) {
    when {
        value is JsonNull -> bindString(index, null)
        value.isString && "BLOB" in declaredType -> bindBytes(index, Base64.decode(value.content))
        value.isString -> bindString(index, value.content)
        value.longOrNull != null -> bindLong(index, value.longOrNull)
        value.doubleOrNull != null -> bindDouble(index, value.doubleOrNull)
        else -> bindString(index, value.content)
    }
}

internal fun <T> SqlDriver.queryRows(
    sql: String,
    parameters: Int = 0,
    binders: (SqlPreparedStatement.() -> Unit)? = null,
    map: (SqlCursor) -> T,
): List<T> =
    executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor ->
            val rows = mutableListOf<T>()
            while (cursor.next().value) rows += map(cursor)
            QueryResult.Value(rows)
        },
        parameters = parameters,
        binders = binders,
    ).value

/** An insert of the columns [names] that updates the row already holding the same [key]. */
internal fun upsertSql(table: String, key: String, names: List<String>): String {
    val updates = names.filter { it != key }
    val conflict =
        if (updates.isEmpty()) {
            "DO NOTHING"
        } else {
            "DO UPDATE SET " + updates.joinToString { "${SqliteTables.quote(it)} = excluded.${SqliteTables.quote(it)}" }
        }
    val columns = names.joinToString { SqliteTables.quote(it) }
    val values = names.joinToString { "?" }
    return "INSERT INTO ${SqliteTables.quote(table)} ($columns) VALUES ($values) " +
        "ON CONFLICT(${SqliteTables.quote(key)}) $conflict"
}
