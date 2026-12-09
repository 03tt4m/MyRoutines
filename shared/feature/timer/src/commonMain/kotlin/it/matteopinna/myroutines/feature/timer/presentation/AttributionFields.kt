package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.core.ledger.Attribution
import it.matteopinna.myroutines.core.ledger.AttributionTarget
import it.matteopinna.myroutines.core.ledger.validAttributions
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.timer.domain.AttributionOption
import it.matteopinna.myroutines.feature.timer.resources.Res
import it.matteopinna.myroutines.feature.timer.resources.counts_add
import it.matteopinna.myroutines.feature.timer.resources.counts_goal
import it.matteopinna.myroutines.feature.timer.resources.counts_hint
import it.matteopinna.myroutines.feature.timer.resources.counts_missing
import it.matteopinna.myroutines.feature.timer.resources.counts_project
import it.matteopinna.myroutines.feature.timer.resources.counts_remove
import it.matteopinna.myroutines.feature.timer.resources.counts_routine
import it.matteopinna.myroutines.feature.timer.resources.counts_split
import it.matteopinna.myroutines.feature.timer.resources.counts_task
import it.matteopinna.myroutines.feature.timer.resources.counts_title
import it.matteopinna.myroutines.feature.timer.resources.counts_total
import org.jetbrains.compose.resources.stringResource

/** "Conta per": the chosen items with their share in percent (ADR 0020). */
@Composable
internal fun AttributionFields(form: ActivityExtrasForm, options: List<AttributionOption>) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(stringResource(Res.string.counts_title), style = MaterialTheme.typography.titleSmall)
        if (form.attributions.isEmpty()) Hint(stringResource(Res.string.counts_hint))
        form.attributions.forEach { AttributionRow(form, it, options) }
        if (!validAttributions(form.attributions)) {
            Text(
                stringResource(Res.string.counts_total, form.total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            AddMenu(options, form::add)
            if (form.attributions.size > 1) {
                TextButton(onClick = form::splitEqually) { Text(stringResource(Res.string.counts_split)) }
            }
        }
    }
}

@Composable
private fun AttributionRow(form: ActivityExtrasForm, item: Attribution, options: List<AttributionOption>) {
    val option = options.firstOrNull { it.type == item.type && it.id == item.targetId }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
    ) {
        Text(
            option?.let { label(it.type, it.title) } ?: stringResource(Res.string.counts_missing),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value =
                item.weight
                    .takeIf { it > 0 }
                    ?.toString()
                    .orEmpty(),
            onValueChange = { form.setWeight(item, it) },
            suffix = { Text("%") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(96.dp),
        )
        IconButton(onClick = { form.remove(item) }) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.counts_remove))
        }
    }
}

@Composable
private fun AddMenu(options: List<AttributionOption>, onAdd: (AttributionOption) -> Unit) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, enabled = options.isNotEmpty()) {
        Text(stringResource(Res.string.counts_add))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        options.forEach { option ->
            DropdownMenuItem(
                text = { Text(label(option.type, option.title)) },
                onClick = {
                    open = false
                    onAdd(option)
                },
            )
        }
    }
}

@Composable
private fun label(type: AttributionTarget, title: String): String {
    val kind =
        when (type) {
            AttributionTarget.TASK -> Res.string.counts_task
            AttributionTarget.PROJECT -> Res.string.counts_project
            AttributionTarget.ROUTINE -> Res.string.counts_routine
            AttributionTarget.GOAL -> Res.string.counts_goal
        }
    return stringResource(kind, title)
}
