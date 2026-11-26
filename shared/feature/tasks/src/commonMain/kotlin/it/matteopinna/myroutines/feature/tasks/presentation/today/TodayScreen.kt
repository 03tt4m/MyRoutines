package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.EmptyState
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.itemMotion
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.BypassDialog
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TaskRow
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.today_agenda
import it.matteopinna.myroutines.feature.tasks.resources.today_empty
import it.matteopinna.myroutines.feature.tasks.resources.today_inbox_count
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
    val spacing = AppTheme.spacing

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item(key = "header") { PageHeader(title = title) }
        val current = state ?: return@LazyColumn
        // Other areas (calendar, routines) are passed in by the shell: feature modules do not depend on each other.
        sections.forEach { section ->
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
                    if (current.overdueProposal.isNotEmpty()) {
                        item(key = "overdue") {
                            OverdueCard(
                                count = current.overdueProposal.size,
                                onMoveToday = { viewModel.moveOverdue(0) },
                                onMoveTomorrow = { viewModel.moveOverdue(1) },
                                onLater = viewModel::dismissOverdue,
                                modifier = Modifier.widthIn(max = 720.dp),
                            )
                        }
                    }
                    if (current.agenda.isEmpty()) {
                        item(key = "empty") { EmptyState(stringResource(Res.string.today_empty)) }
                    } else {
                        item(key = "agenda") { SectionHeader(stringResource(Res.string.today_agenda)) }
                        items(current.agenda, key = { it.id }) { task ->
                            TaskRow(
                                task = task,
                                today = current.today,
                                onToggle = { viewModel.toggleCompleted(task) },
                                onOpen = { onOpenTask(task.id) },
                                modifier = itemMotion().widthIn(max = 720.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
