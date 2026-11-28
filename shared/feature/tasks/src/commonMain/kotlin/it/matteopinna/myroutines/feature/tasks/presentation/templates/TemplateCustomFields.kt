package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldValues
import it.matteopinna.myroutines.feature.tasks.domain.LinkChoice
import it.matteopinna.myroutines.feature.tasks.presentation.fields.CustomFieldsCard
import it.matteopinna.myroutines.feature.tasks.presentation.fields.FieldsState
import kotlinx.datetime.LocalDate

@Composable
internal fun TemplateCustomFields(
    fields: List<CustomField>,
    values: Map<String, String>,
    linkTargets: List<LinkChoice>,
    today: LocalDate,
    onValuesChange: (Map<String, String>) -> Unit,
) {
    CustomFieldsCard(
        state = FieldsState(fields, values, FieldValues.calculated(fields, values), linkTargets),
        today = today,
    ) { field, input, _ ->
        val normalized = FieldValues.normalize(field, input)
        if (normalized == null) {
            false
        } else {
            onValuesChange(
                if (normalized.isEmpty()) {
                    values - field.id
                } else {
                    values + (field.id to normalized)
                },
            )
            true
        }
    }
}
