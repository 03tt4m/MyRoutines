package it.matteopinna.myroutines.feature.search.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.domain.SearchResult
import it.matteopinna.myroutines.feature.search.resources.Res
import it.matteopinna.myroutines.feature.search.resources.detail_archived
import it.matteopinna.myroutines.feature.search.resources.detail_closed
import it.matteopinna.myroutines.feature.search.resources.detail_due
import it.matteopinna.myroutines.feature.search.resources.filter_all
import it.matteopinna.myroutines.feature.search.resources.filter_archive
import it.matteopinna.myroutines.feature.search.resources.palette_command
import it.matteopinna.myroutines.feature.search.resources.palette_min_chars
import it.matteopinna.myroutines.feature.search.resources.palette_no_results
import it.matteopinna.myroutines.feature.search.resources.palette_no_results_archive
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FilterRow(
    state: SearchUiState,
    onAll: () -> Unit,
    onKind: (SearchKind) -> Unit,
    onArchive: (Boolean) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    ) {
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = state.filter.kinds.isEmpty(),
            onClick = onAll,
            label = { Text(stringResource(Res.string.filter_all)) },
        )
        SearchKind.entries.forEach { kind ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = kind in state.filter.kinds,
                onClick = { onKind(kind) },
                label = { Text(stringResource(kind.label())) },
            )
        }
        FilterChip(
            shape = MaterialTheme.shapes.small,
            selected = state.filter.includeArchived,
            onClick = { onArchive(!state.filter.includeArchived) },
            label = { Text(stringResource(Res.string.filter_archive)) },
        )
    }
}

@Composable
internal fun EntryRow(entry: Entry, selected: Boolean, onClick: () -> Unit) {
    val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val colors = ListItemDefaults.colors(containerColor = container)
    when (entry) {
        is Entry.Run -> {
            ListItem(
                headlineContent = { Text(entry.command.title) },
                leadingContent = { Icon(entry.command.icon, contentDescription = null) },
                trailingContent = { TrailingLabel(stringResource(Res.string.palette_command)) },
                colors = colors,
                modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
            )
        }

        is Entry.Open -> {
            val detail = detail(entry.result)
            ListItem(
                headlineContent = { Text(entry.result.title, maxLines = 1) },
                supportingContent = if (detail.isEmpty()) null else ({ Text(detail, maxLines = 1) }),
                leadingContent = { Icon(entry.result.kind.icon(), contentDescription = null) },
                trailingContent = { TrailingLabel(stringResource(entry.result.kind.label())) },
                colors = colors,
                modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
            )
        }
    }
}

@Composable
private fun TrailingLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun detail(result: SearchResult): String {
    val parts = mutableListOf<String>()
    result.date?.let { day ->
        parts +=
            if (result.kind == SearchKind.TASK) stringResource(Res.string.detail_due, day.format()) else day.format()
    }
    if (result.location.isNotBlank()) parts += result.location
    if (result.archived) {
        parts += stringResource(Res.string.detail_archived)
    } else if (result.closed) {
        parts += stringResource(Res.string.detail_closed)
    }
    return parts.joinToString(" · ")
}

/** dd/MM/yyyy, the default regional format (spec §12). */
private fun LocalDate.format(): String =
    "${day.toString().padStart(2, '0')}/${month.number.toString().padStart(2, '0')}/$year"

@Composable
internal fun Footer(state: SearchUiState, hasResults: Boolean) {
    val text =
        when {
            state.query.isBlank() || hasResults -> {
                null
            }

            !state.searching -> {
                stringResource(Res.string.palette_min_chars)
            }

            state.settled -> {
                val none = stringResource(Res.string.palette_no_results, state.query.trim())
                if (state.filter.includeArchived) {
                    none
                } else {
                    "$none ${stringResource(
                        Res.string.palette_no_results_archive,
                    )}"
                }
            }

            else -> {
                null
            }
        } ?: return
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(AppTheme.spacing.cardGap),
    )
}
