package it.matteopinna.myroutines.feature.search.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.domain.SearchResult
import it.matteopinna.myroutines.feature.search.resources.Res
import it.matteopinna.myroutines.feature.search.resources.detail_archived
import it.matteopinna.myroutines.feature.search.resources.detail_closed
import it.matteopinna.myroutines.feature.search.resources.detail_due
import it.matteopinna.myroutines.feature.search.resources.filter_all
import it.matteopinna.myroutines.feature.search.resources.filter_archive
import it.matteopinna.myroutines.feature.search.resources.palette_clear
import it.matteopinna.myroutines.feature.search.resources.palette_command
import it.matteopinna.myroutines.feature.search.resources.palette_hint_desktop
import it.matteopinna.myroutines.feature.search.resources.palette_min_chars
import it.matteopinna.myroutines.feature.search.resources.palette_no_results
import it.matteopinna.myroutines.feature.search.resources.palette_no_results_archive
import it.matteopinna.myroutines.feature.search.resources.palette_placeholder
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private sealed interface Entry {
    data class Run(
        val command: Command,
    ) : Entry

    data class Open(
        val result: SearchResult,
    ) : Entry
}

private val PALETTE_MAX_WIDTH = 640.dp
private val PALETTE_MAX_HEIGHT = 560.dp

/**
 * Commands, navigation and universal search in one box (spec §11): Ctrl+K on Windows, the search button on Android.
 * Commands that match come first, then hits from the user's data. Arrows and Enter work from the keyboard.
 */
@Composable
fun CommandPalette(
    commands: List<Command>,
    onOpenResult: (SearchResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel = koinViewModel<SearchViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    var selected by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val desktop = AppTheme.platformStyle == PlatformStyle.DESKTOP

    val entries =
        remember(commands, state.query, state.results) {
            filterCommands(commands, state.query).map<Command, Entry>(Entry::Run) +
                state.results.map(Entry::Open)
        }
    val activate: (Entry) -> Unit = { entry ->
        onDismiss()
        when (entry) {
            is Entry.Run -> entry.command.run()
            is Entry.Open -> onOpenResult(entry.result)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.reset()
        focus.requestFocus()
    }
    // A new list starts on its first row; the selection follows the keyboard.
    LaunchedEffect(state.query, state.filter) { selected = 0 }
    LaunchedEffect(selected, entries.size) {
        if (entries.isNotEmpty()) listState.animateScrollToItem(selected.coerceIn(0, entries.lastIndex))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.padding(AppTheme.spacing.cardGap).widthIn(max = PALETTE_MAX_WIDTH).fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.cardGap),
                modifier = Modifier.padding(AppTheme.spacing.cardGap).heightIn(max = PALETTE_MAX_HEIGHT),
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = { Text(stringResource(Res.string.palette_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setQuery("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = stringResource(Res.string.palette_clear))
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { entries.getOrNull(selected)?.let(activate) }),
                    modifier =
                        Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionDown -> {
                                    selected = (selected + 1).coerceAtMost(entries.lastIndex.coerceAtLeast(0))
                                    true
                                }

                                Key.DirectionUp -> {
                                    selected = (selected - 1).coerceAtLeast(0)
                                    true
                                }

                                Key.Enter, Key.NumPadEnter -> {
                                    entries.getOrNull(selected)?.let(activate)
                                    true
                                }

                                else -> {
                                    false
                                }
                            }
                        },
                )
                if (state.searching) {
                    FilterRow(
                        state = state,
                        onAll = viewModel::clearKinds,
                        onKind = viewModel::toggleKind,
                        onArchive = viewModel::setIncludeArchived,
                    )
                }
                LazyColumn(state = listState, modifier = Modifier.weight(1f, fill = false)) {
                    itemsIndexed(entries, key = { _, entry -> entry.key() }) { index, entry ->
                        EntryRow(entry = entry, selected = index == selected, onClick = { activate(entry) })
                    }
                    item(key = "footer") { Footer(state = state, hasResults = state.results.isNotEmpty()) }
                }
                if (desktop) {
                    Text(
                        stringResource(Res.string.palette_hint_desktop),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun Entry.key(): String =
    when (this) {
        is Entry.Run -> "c:${command.id}"
        is Entry.Open -> "r:${result.kind}:${result.id}"
    }

@Composable
private fun FilterRow(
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
            selected = state.filter.kinds.isEmpty(),
            onClick = onAll,
            label = { Text(stringResource(Res.string.filter_all)) },
        )
        SearchKind.entries.forEach { kind ->
            FilterChip(
                selected = kind in state.filter.kinds,
                onClick = { onKind(kind) },
                label = { Text(stringResource(kind.label())) },
            )
        }
        FilterChip(
            selected = state.filter.includeArchived,
            onClick = { onArchive(!state.filter.includeArchived) },
            label = { Text(stringResource(Res.string.filter_archive)) },
        )
    }
}

@Composable
private fun EntryRow(entry: Entry, selected: Boolean, onClick: () -> Unit) {
    val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val colors = ListItemDefaults.colors(containerColor = container)
    when (entry) {
        is Entry.Run -> {
            ListItem(
                headlineContent = { Text(entry.command.title) },
                leadingContent = { Icon(entry.command.icon, contentDescription = null) },
                trailingContent = { TrailingLabel(stringResource(Res.string.palette_command)) },
                colors = colors,
                modifier = Modifier.clickable(onClick = onClick),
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
                modifier = Modifier.clickable(onClick = onClick),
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
private fun Footer(state: SearchUiState, hasResults: Boolean) {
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
