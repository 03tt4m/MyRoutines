package it.matteopinna.myroutines.sync.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.database.Google_calendar
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.sync.resources.Res
import it.matteopinna.myroutines.sync.resources.copy_category_calendar_default
import it.matteopinna.myroutines.sync.resources.copy_category_calendars
import it.matteopinna.myroutines.sync.resources.copy_rule_close
import it.matteopinna.myroutines.sync.resources.copy_rule_none_categories
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryCalendarsDialog(
    state: CopyState,
    calendars: List<Google_calendar>,
    onChoose: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.copy_category_calendars)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group),
            ) {
                if (state.categories.isEmpty()) Hint(stringResource(Res.string.copy_rule_none_categories))
                state.categories.forEach { category ->
                    val chosen = state.categoryCalendars[category.id]
                    Text(category.name, style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                        FilterChip(
                            shape = MaterialTheme.shapes.small,
                            selected = chosen == null,
                            onClick = { onChoose(category.id, null) },
                            label = { Text(stringResource(Res.string.copy_category_calendar_default)) },
                        )
                        calendars.forEach { calendar ->
                            FilterChip(
                                shape = MaterialTheme.shapes.small,
                                selected = chosen == calendar.google_id,
                                onClick = { onChoose(category.id, calendar.google_id) },
                                label = { Text(calendar.title) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.copy_rule_close)) }
        },
    )
}
