package it.matteopinna.myroutines.feature.calendar.presentation.quick

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import it.matteopinna.myroutines.designsystem.component.ShowMessages
import it.matteopinna.myroutines.feature.calendar.domain.CalendarEvent
import it.matteopinna.myroutines.feature.calendar.presentation.SeriesQuestion
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun rememberQuickCards(
    onOpenTask: (String) -> Unit,
    onNewEvent: (String?, CalendarEvent) -> Unit,
    onDeleteTask: ((String) -> Unit)? = null,
): QuickCards {
    val viewModel = koinViewModel<QuickViewModel>()
    ShowMessages(viewModel.messages)
    SeriesQuestion(viewModel.series)
    val openTask by rememberUpdatedState(onOpenTask)
    val newEvent by rememberUpdatedState(onNewEvent)
    val deleteTask by rememberUpdatedState(onDeleteTask)
    return remember(viewModel) { QuickCards(viewModel, { openTask }, { newEvent }, { deleteTask }) }
}
