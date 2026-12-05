package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.database.Item_template
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.TemplateKind
import it.matteopinna.myroutines.feature.tasks.domain.TemplateSummary

internal fun Item_template.toDomain(): ItemTemplate {
    val kind = TemplateKind.fromStorage(kind)
    val summary =
        when (kind) {
            TemplateKind.TASK -> TemplatePayloads.task(payload)?.summary()
            TemplateKind.PROJECT -> TemplatePayloads.project(payload)?.summary()
        }
    return ItemTemplate(id, kind, name, description, summary ?: TemplateSummary())
}
