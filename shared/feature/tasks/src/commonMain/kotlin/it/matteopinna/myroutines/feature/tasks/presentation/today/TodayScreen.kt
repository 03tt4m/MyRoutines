package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.itemMotion
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.ParentCompletionDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.StateReasonDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.today_agenda
import it.matteopinna.myroutines.feature.tasks.resources.today_empty
import it.matteopinna.myroutines.feature.tasks.resources.today_inbox_count
import it.matteopinna.myroutines.feature.tasks.resources.today_reschedule
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Today: what is late, due or planned today, and ASAP, plus today's events, routines and goals. Tapping a task opens it in Attività. */
@Composable
fun TodayScreen(
    title: String,
    onOpenTask: (String) -> Unit,
    onOpenInbox: () -> Unit,
    modifier: Modifier = Modifier,
    routines: @Composable () -> Unit = {},
    goals: @Composable () -> Unit = {},
    events: @Composable () -> Unit = {},
    sections: List<TodaySection> = TodaySection.default,
) {
    val viewModel = koinViewModel<TodayViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ShowMessages(viewModel.messages)
    BypassDialog(viewModel.actions)
    ParentCompletionDialog(viewModel.actions)
    StateReasonDialog(viewModel.actions)
    val current = state

    // Other areas (calendar, routines) are passed in by the shell: feature modules do not depend on each other.
    val sectionItems: LazyListScope.(TodaySection) -> Unit = { section ->
        if (current != null) {
            when (section) {
                TodaySection.INBOX -> {
                    if (current.inboxCount > 0) {
                        item(key = "inbox") {
                            TextButton(onClick = onOpenInbox) {
                                Text(stringResource(Res.string.today_inbox_count, current.inboxCount))
                            }
                        }
                    }
                }

                TodaySection.EVENTS -> {
                    item(key = "events") { events() }
                }

                TodaySection.ROUTINES -> {
                    item(key = "routines") { routines() }
                }

                TodaySection.GOALS -> {
                    item(key = "goals") { goals() }
                }

                TodaySection.AGENDA -> {
                    agendaItems(current, viewModel, onOpenTask)
                }
            }
        }
    }

    TodayLayout(title, sections, sectionItems, modifier)
}

/** The overdue proposal and the tasks of the day. */
private fun LazyListScope.agendaItems(current: TodayUiState, viewModel: TodayViewModel, onOpenTask: (String) -> Unit) {
    if (current.overdueProposal.isNotEmpty()) {
        item(key = "overdue") {
            OverdueCard(
                count = current.overdueProposal.size,
                onMoveToday = { viewModel.moveOverdue(0) },
                onMoveTomorrow = { viewModel.moveOverdue(1) },
                onLater = viewModel::dismissOverdue,
                modifier = Modifier.widthIn(max = LayoutWidths.contentMax),
            )
        }
    }
    if (current.toReschedule.isNotEmpty()) {
        item(key = "reschedule-header") { SectionHeader(stringResource(Res.string.today_reschedule)) }
        items(current.toReschedule, key = { "reschedule-${it.id}" }) { task ->
            TaskRow(
                task = task,
                today = current.today,
                onToggle = { viewModel.toggleCompleted(task) },
                onOpen = { onOpenTask(task.id) },
                modifier = itemMotion().widthIn(max = LayoutWidths.contentMax),
            )
        }
    }
    if (current.agenda.isEmpty()) {
        if (current.toReschedule.isEmpty()) {
            item(key = "empty") { EmptyState(stringResource(Res.string.today_empty)) }
        }
    } else {
        item(key = "agenda") { SectionHeader(stringResource(Res.string.today_agenda)) }
        items(current.agenda, key = { it.id }) { task ->
            TaskRow(
                task = task,
                today = current.today,
                onToggle = { viewModel.toggleCompleted(task) },
                onOpen = { onOpenTask(task.id) },
                modifier = itemMotion().widthIn(max = LayoutWidths.contentMax),
            )
        }
    }
}

@Composable
private fun TodayLayout(
    title: String,
    sections: List<TodaySection>,
    sectionItems: LazyListScope.(TodaySection) -> Unit,
    modifier: Modifier,
) {
    val spacing = AppTheme.spacing
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (LayoutWidths.isWide(maxWidth)) {
            // Wide window (style guide): the tasks of the day on the left, calendar, routines and goals beside them.
            val main = sections.filter { it in MAIN_SECTIONS }
            val side = sections.filterNot { it in MAIN_SECTIONS }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                LazyColumn(
                    modifier = Modifier.weight(1f).widthIn(max = LayoutWidths.contentMax).fillMaxHeight(),
                    contentPadding = PaddingValues(start = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
                    verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
                ) {
                    item(key = "header") { PageHeader(title = title) }
                    main.forEach { sectionItems(it) }
                }
                if (side.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = LayoutWidths.sideMax).weight(0.8f).fillMaxHeight(),
                        contentPadding =
                            PaddingValues(
                                end = spacing.pageHorizontal,
                                top = HEADER_OFFSET,
                                bottom = BOTTOM_SPACE,
                            ),
                        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
                    ) {
                        side.forEach { sectionItems(it) }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
                verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
            ) {
                item(key = "header") { PageHeader(title = title) }
                sections.forEach { sectionItems(it) }
            }
        }
    }
}

/** Sections that stay in the main column on a wide window; the others go to the side column. */
private val MAIN_SECTIONS = setOf(TodaySection.INBOX, TodaySection.AGENDA)

/** Lines the side column up with the first card under the page title. */
private val HEADER_OFFSET = 72.dp

/** Room under the last row for the floating buttons. */
private val BOTTOM_SPACE = 96.dp
