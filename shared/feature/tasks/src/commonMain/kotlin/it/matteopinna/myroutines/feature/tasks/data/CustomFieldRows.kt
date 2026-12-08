package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Custom_field
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.LinkTarget
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What `custom_field.config` holds; only the settings of the field's kind are kept. */
@Serializable
private data class FieldConfig(
    val options: List<String> = emptyList(),
    val formula: String = "",
    val target: String? = null,
)

private val configJson = Json { ignoreUnknownKeys = true }

internal fun configOf(field: CustomField): String =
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
        entityId = entity_id,
    )
}
