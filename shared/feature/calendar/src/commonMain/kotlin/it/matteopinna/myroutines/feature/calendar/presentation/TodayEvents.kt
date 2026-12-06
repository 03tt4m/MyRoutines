package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.today_calendar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TodayEvents(onOpenCalendar: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<TodayEventsViewModel>()
    val items by viewModel.items.collectAsStateWithLifecycle()
    if (items.isEmpty()) return
    Column(modifier.widthIn(max = LayoutWidths.contentMax)) {
        SectionHeader(stringResource(Res.string.today_calendar))
        items.forEach { item -> AgendaRow(item, onClick = { onOpenCalendar() }) }
    }
}
