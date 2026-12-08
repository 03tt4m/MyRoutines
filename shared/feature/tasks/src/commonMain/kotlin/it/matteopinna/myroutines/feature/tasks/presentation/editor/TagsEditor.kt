package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.tasks.domain.Label
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.editor_tag_add
import it.matteopinna.myroutines.feature.tasks.resources.editor_tag_create
import it.matteopinna.myroutines.feature.tasks.resources.editor_tag_remove
import it.matteopinna.myroutines.feature.tasks.resources.editor_tags
import org.jetbrains.compose.resources.stringResource

/** Linked tags as removable chips, other tags as suggestions, and a field for a new one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsEditor(
    linked: List<Label>,
    all: List<Label>,
    onToggle: (Label) -> Unit,
    onAdd: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    val add = {
        onAdd(text)
        text = ""
    }
    Text(stringResource(Res.string.editor_tags), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        linked.forEach { tag ->
            InputChip(
                selected = true,
                onClick = { onToggle(tag) },
                label = { Text(tag.name) },
                leadingIcon = { ColorDot(labelColor(tag.color)) },
                trailingIcon = {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.editor_tag_remove, tag.name),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
        val linkedIds = linked.map { it.id }.toSet()
        val query = text.trim()
        all
            .filter { it.id !in linkedIds && (query.isEmpty() || it.name.contains(query, ignoreCase = true)) }
            .take(MAX_SUGGESTIONS)
            .forEach { tag ->
                AssistChip(
                    onClick = {
                        onToggle(tag)
                        text = ""
                    },
                    label = { Text(tag.name) },
                    leadingIcon = { ColorDot(labelColor(tag.color)) },
                )
            }
        if (query.isNotEmpty() && all.none { it.name.equals(query, ignoreCase = true) }) {
            AssistChip(onClick = add, label = { Text(stringResource(Res.string.editor_tag_create, query)) })
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(stringResource(Res.string.editor_tag_add)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) add() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

private const val MAX_SUGGESTIONS = 8
