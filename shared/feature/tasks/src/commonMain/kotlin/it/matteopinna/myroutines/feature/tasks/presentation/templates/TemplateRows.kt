package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.tasks.domain.CustomField
import it.matteopinna.myroutines.feature.tasks.domain.FieldKind
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.domain.LinkTarget
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.delete
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_boolean
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_calculated
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_date
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_datetime
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_duration
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_link
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_number
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_percentage
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_rating
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_select
import it.matteopinna.myroutines.feature.tasks.resources.field_kind_text
import it.matteopinna.myroutines.feature.tasks.resources.field_move_down
import it.matteopinna.myroutines.feature.tasks.resources.field_move_up
import it.matteopinna.myroutines.feature.tasks.resources.link_target_goal
import it.matteopinna.myroutines.feature.tasks.resources.link_target_project
import it.matteopinna.myroutines.feature.tasks.resources.link_target_routine
import it.matteopinna.myroutines.feature.tasks.resources.link_target_task
import it.matteopinna.myroutines.feature.tasks.resources.template_create_from_scratch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun FieldKind.label(): StringResource =
    when (this) {
        FieldKind.TEXT -> Res.string.field_kind_text
        FieldKind.NUMBER -> Res.string.field_kind_number
        FieldKind.BOOLEAN -> Res.string.field_kind_boolean
        FieldKind.DATE -> Res.string.field_kind_date
        FieldKind.DATETIME -> Res.string.field_kind_datetime
        FieldKind.SELECT -> Res.string.field_kind_select
        FieldKind.RATING -> Res.string.field_kind_rating
        FieldKind.DURATION -> Res.string.field_kind_duration
        FieldKind.PERCENTAGE -> Res.string.field_kind_percentage
        FieldKind.CALCULATED -> Res.string.field_kind_calculated
        FieldKind.LINK -> Res.string.field_kind_link
    }

internal fun LinkTarget.label(): StringResource =
    when (this) {
        LinkTarget.TASK -> Res.string.link_target_task
        LinkTarget.PROJECT -> Res.string.link_target_project
        LinkTarget.GOAL -> Res.string.link_target_goal
        LinkTarget.ROUTINE -> Res.string.link_target_routine
    }

@Composable
internal fun NewTemplateButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.padding(end = ButtonDefaults.IconSpacing),
        )
        Text(stringResource(Res.string.template_create_from_scratch))
    }
}

@Composable
internal fun FieldRow(
    field: CustomField,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(
                min = 48.dp,
            ).clickable(role = Role.Button, onClick = onEdit)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(field.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(field.kind.label()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(Res.string.field_move_up))
        }
        IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(Res.string.field_move_down))
        }
    }
}

@Composable
internal fun TemplateRow(template: ItemTemplate, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(
                min = 48.dp,
            ).clickable(role = Role.Button, onClick = onEdit)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(template.name, style = MaterialTheme.typography.bodyLarge)
            val detail = listOf(template.description, summaryText(template.summary)).filter { it.isNotBlank() }
            if (detail.isNotEmpty()) {
                Text(
                    detail.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(Res.string.delete))
        }
    }
}
