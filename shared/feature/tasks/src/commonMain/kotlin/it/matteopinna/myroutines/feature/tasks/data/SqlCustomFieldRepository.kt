package it.matteopinna.myroutines.feature.tasks.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.database.Custom_field
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOperation
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.database.write
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.CustomFieldRepository
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.domain.LinkTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

internal class SqlCustomFieldRepository(
    private val database: MyRoutinesDatabase,
    private val outbox: SyncOutbox,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
) : CustomFieldRepository {
    private val fields = database.customFieldQueries

    override fun observeFields(scope: FieldScope): Flow<List<CustomField>> =
        fields.selectAll().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { it.toDomain() }.filter { it.scope == scope }
        }

    override suspend fun saveField(field: CustomField): Outcome<String> =
        database
            .write(dispatchers) {
                val all = fields.selectAll().executeAsList().map { it.toDomain() }
                field.validate(all)?.let { throw ValidationException(it) }
                insertOrUpdate(field)
            }.unwrapValidation()

    private fun insertOrUpdate(field: CustomField): String {
        val now = now()
        val existing = field.id.takeIf { it.isNotBlank() }?.let { fields.selectById(it).executeAsOneOrNull() }
        val id = existing?.id ?: ids.newId()
        if (existing == null) {
            fields.insert(
                id = id,
                scope = field.scope.name,
                name = field.name.trim(),
                kind = field.kind.name,
                config = configOf(field),
                position = fields.maxPosition(field.scope.name).executeAsOne() + 1,
                created_at = now,
                updated_at = now,
            )
        } else {
            // The kind is fixed at creation: only name and settings change.
            val kept = field.copy(kind = FieldKind.fromStorage(existing.kind))
            fields.update(name = field.name.trim(), config = configOf(kept), updatedAt = now, id = id)
        }
        recordField(id)
        return id
    }

    override suspend fun moveField(id: String, offset: Int): Outcome<Unit> =
        database.write(dispatchers) {
            val field = fields.selectById(id).executeAsOneOrNull() ?: return@write
            val siblings =
                fields
                    .selectAll()
                    .executeAsList()
                    .filter { it.scope == field.scope }
                    .toMutableList()
            val from = siblings.indexOfFirst { it.id == id }
            val to = from + offset
            if (from < 0 || to !in siblings.indices) return@write
            siblings.add(to, siblings.removeAt(from))
            val now = now()
            siblings.forEachIndexed { index, row ->
                if (row.position != index.toLong()) {
                    fields.setPosition(position = index.toLong(), updatedAt = now, id = row.id)
                    recordField(row.id)
                }
            }
        }

    override suspend fun deleteField(id: String): Outcome<Unit> =
        database.write(dispatchers) {
            val now = now()
            fields.selectValueIdsForField(id).executeAsList().forEach { valueId ->
                fields.setValueDeleted(deletedAt = now, updatedAt = now, id = valueId)
                recordValue(valueId)
            }
            fields.setDeleted(deletedAt = now, updatedAt = now, id = id)
            recordField(id)
        }

    override fun observeValues(entityId: String): Flow<Map<String, String>> =
        fields.selectValues(entityId).asFlow().mapToList(dispatchers.io).map { rows ->
            // Newest first: the first row of a field wins over copies made offline on another device.
            rows.groupBy { it.field_id }.mapValues { (_, values) -> values.first().value_ }
        }

    override fun observeTaskValues(): Flow<Map<String, Map<String, String>>> =
        fields.selectTaskValues().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.groupBy { it.entity_id }.mapValues { (_, taskRows) ->
                taskRows.groupBy { it.field_id }.mapValues { (_, values) -> values.first().value_ }
            }
        }

    override suspend fun setValue(fieldId: String, entityId: String, value: String): Outcome<Unit> =
        database.write(dispatchers) { writeValue(fieldId, entityId, value, now()) }

    /** Values of [entityId] inside the caller's transaction (templates use it). */
    internal fun valuesOf(entityId: String): Map<String, String> =
        fields
            .selectValues(entityId)
            .executeAsList()
            .groupBy { it.field_id }
            .mapValues { (_, values) -> values.first().value_ }

    /** Sets or clears one value inside the caller's transaction; leftover copies of the pair are removed. */
    internal fun writeValue(fieldId: String, entityId: String, value: String, now: Long) {
        // A field deleted or never arrived (a template from before) gets no value.
        if (fields.selectById(fieldId).executeAsOneOrNull()?.let { it.deleted_at == null } != true) return
        val rows = fields.selectValueRows(fieldId, entityId).executeAsList().sortedByDescending { it.updated_at }
        val keep = rows.firstOrNull()
        rows.drop(1).forEach {
            fields.setValueDeleted(deletedAt = now, updatedAt = now, id = it.id)
            recordValue(it.id)
        }
        when {
            value.isEmpty() && keep != null -> {
                fields.setValueDeleted(deletedAt = now, updatedAt = now, id = keep.id)
                recordValue(keep.id)
            }

            value.isEmpty() -> {
                Unit
            }

            keep == null -> {
                val id = ids.newId()
                fields.insertValue(id, fieldId, entityId, value, now, now)
                recordValue(id)
            }

            keep.value_ != value -> {
                fields.updateValue(value = value, updatedAt = now, id = keep.id)
                recordValue(keep.id)
            }
        }
    }

    override fun observeLinkTargets(): Flow<List<LinkChoice>> =
        fields.selectLinkTargets().asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { LinkChoice(LinkTarget.fromStorage(it.kind), it.id, it.title) }.sortedBy { it.title.lowercase() }
        }

    private fun recordField(id: String) {
        val row = fields.selectById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.CUSTOM_FIELD,
            id,
            row.version,
            operation,
            SyncPayloads.customField(row),
            SyncPayloads.VERSION,
        )
    }

    private fun recordValue(id: String) {
        val row = fields.selectValueById(id).executeAsOne()
        val operation = if (row.deleted_at == null) SyncOperation.UPSERT else SyncOperation.DELETE
        outbox.record(
            SyncPayloads.CUSTOM_FIELD_VALUE,
            id,
            row.version,
            operation,
            SyncPayloads.customFieldValue(row),
            SyncPayloads.VERSION,
        )
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}

/** What `custom_field.config` holds; only the settings of the field's kind are kept. */
@Serializable
private data class FieldConfig(
    val options: List<String> = emptyList(),
    val formula: String = "",
    val target: String? = null,
)

private val configJson = Json { ignoreUnknownKeys = true }

private fun configOf(field: CustomField): String =
    configJson.encodeToString(
        FieldConfig(
            options =
                if (field.kind ==
                    FieldKind.SELECT
                ) {
                    field.options
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                } else {
                    emptyList()
                },
            formula = if (field.kind == FieldKind.CALCULATED) field.formula.trim() else "",
            target = if (field.kind == FieldKind.LINK) field.target.name else null,
        ),
    )

internal fun Custom_field.toDomain(): CustomField {
    val config = runCatching { configJson.decodeFromString<FieldConfig>(config) }.getOrDefault(FieldConfig())
    return CustomField(
        id = id,
        scope = FieldScope.fromStorage(scope),
        name = name,
        kind = FieldKind.fromStorage(kind),
        options = config.options,
        formula = config.formula,
        target = LinkTarget.fromStorage(config.target),
    )
}
