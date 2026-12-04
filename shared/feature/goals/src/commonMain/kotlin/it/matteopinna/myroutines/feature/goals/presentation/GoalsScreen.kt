package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ColorDot
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.InboxConversion
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.rememberInboxDraft
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.goals_closed
import it.matteopinna.myroutines.feature.goals.resources.goals_empty
import it.matteopinna.myroutines.feature.goals.resources.goals_new
import it.matteopinna.myroutines.feature.goals.resources.goals_open
import it.matteopinna.myroutines.feature.goals.resources.goals_select_hint
import it.matteopinna.myroutines.feature.goals.resources.value_of
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Blank id: the editor creates a new goal. */
private const val NEW = ""

/** Goals (spec §9): list and detail side by side on wide windows, one at a time on phones. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GoalsScreen(
    title: String,
    modifier: Modifier = Modifier,
    conversion: InboxConversion = InboxConversion(),
) {
    val viewModel = koinViewModel<GoalsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var inboxDraft by
        rememberInboxDraft(conversion) {
            selected = NEW
            editing = true
        }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= LayoutWidths.wideFrom
        val listWidth = minOf(maxWidth * 0.45f, LayoutWidths.listMax)
        val current = selected
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            GoalList(
                title = title,
                state = state,
                selectedId = current.takeIf { wide },
                onNew = {
                    inboxDraft = null
                    selected = NEW
                    editing = true
                },
                onOpen = {
                    selected = it
                    editing = false
                },
                modifier = listModifier,
            )
        }
        val detail: @Composable (String) -> Unit = { id ->
            if (editing || id == NEW) {
                val prefill = inboxDraft.takeIf { id == NEW }
                GoalEditor(
                    goalId = id,
                    prefill = prefill,
                    onClose = {
                        editing = false
                        if (id == NEW) selected = null
                    },
                    onSaved = {
                        if (prefill != null) {
                            inboxDraft = null
                            conversion.onSaved(prefill, it)
                        }
                        selected = it
                        editing = false
                    },
                )
            } else {
                GoalDetail(
                    goalId = id,
                    onClose = { selected = null },
                    onEdit = { editing = true },
                    onOpenGoal = { selected = it },
                )
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.width(listWidth).fillMaxHeight())
                Box(Modifier.weight(1f).fillMaxHeight().padding(start = AppTheme.spacing.cardGap)) {
                    if (current == null) {
                        EmptyState(stringResource(Res.string.goals_select_hint), Modifier.padding(top = 72.dp))
                    } else {
                        detail(current)
                    }
                }
            }
        } else if (current == null) {
            list(Modifier.fillMaxSize())
        } else {
            BackHandler {
                if (editing && current != NEW) editing = false else selected = null
            }
            detail(current)
        }
    }
}

@Composable
private fun GoalList(
    title: String,
    state: GoalsUiState?,
    selectedId: String?,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item {
            PageHeader(title = title) {
                FilledTonalButton(onClick = onNew) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(stringResource(Res.string.goals_new), Modifier.padding(start = ButtonDefaults.IconSpacing))
                }
            }
        }
        if (state == null) return@LazyColumn
        if (state.open.isEmpty() && state.closed.isEmpty()) {
            item { EmptyState(stringResource(Res.string.goals_empty), Modifier.padding(top = 48.dp)) }
            return@LazyColumn
        }
        if (state.open.isNotEmpty()) item { SectionHeader(stringResource(Res.string.goals_open)) }
        items(state.open, key = { it.goal.id }) { status ->
            GoalRow(status, status.goal.id == selectedId, state.today) { onOpen(status.goal.id) }
        }
        if (state.closed.isNotEmpty()) {
            item { SectionHeader(stringResource(Res.string.goals_closed)) }
            items(state.closed, key = { it.goal.id }) { status ->
                GoalRow(status, status.goal.id == selectedId, state.today) { onOpen(status.goal.id) }
            }
        }
    }
}

@Composable
internal fun GoalRow(status: GoalStatus, selected: Boolean, today: LocalDate, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val goal = status.goal
    val riskColor = status.risk.level.color()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.denseRowGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ColorDot(labelColor(goal.color))
            Text(
                goal.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Badge(stringResource(status.badge()), riskColor)
        }
        Text(
            listOf(
                stringResource(
                    Res.string.value_of,
                    formatAmount(goal.kind, goal.unit, status.value),
                    formatAmount(goal.kind, goal.unit, status.levels.target),
                ),
                stringResource(goal.period.label()),
                windowLabel(status.window, goal.period, today),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        if (goal.state.isOpen) LevelsBar(status.levels, status.value, riskColor)
    }
}
