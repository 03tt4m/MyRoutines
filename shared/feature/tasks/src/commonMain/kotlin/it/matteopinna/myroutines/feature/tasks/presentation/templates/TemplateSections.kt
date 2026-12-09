package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.FieldScope
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.fields_add
import it.matteopinna.myroutines.feature.tasks.resources.fields_projects
import it.matteopinna.myroutines.feature.tasks.resources.fields_tasks
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The custom fields of tasks or of projects, with the button that adds one. */
@Composable
internal fun FieldListSection(
    scope: FieldScope,
    fields: List<CustomField>,
    onEdit: (CustomField) -> Unit,
    onMove: (CustomField, Int) -> Unit,
) {
    val title = if (scope == FieldScope.TASK) Res.string.fields_tasks else Res.string.fields_projects
    SectionHeader(stringResource(title))
    fields.forEachIndexed { index, field ->
        FieldRow(
            field = field,
            canMoveUp = index > 0,
            canMoveDown = index < fields.lastIndex,
            onEdit = { onEdit(field) },
            onMove = { onMove(field, it) },
        )
    }
    TextButton(onClick = { onEdit(CustomField("", scope, "", FieldKind.TEXT)) }) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.padding(end = ButtonDefaults.IconSpacing),
        )
        Text(stringResource(Res.string.fields_add))
    }
}

@Composable
internal fun TemplateListSection(
    title: StringResource,
    templates: List<ItemTemplate>,
    onCreate: () -> Unit,
    onRename: (ItemTemplate) -> Unit,
    onDelete: (ItemTemplate) -> Unit,
) {
    SectionHeader(stringResource(title))
    NewTemplateButton(onCreate)
    templates.forEach { template ->
        TemplateRow(template, { onRename(template) }, { onDelete(template) })
    }
}
