package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.presentation.quick.QuickCards
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private val SIDE_EDITOR_WIDTH = 440.dp

private val SIDE_QUICK_WIDTH = 360.dp

/** A wide window starts on the week, a narrow one on three days. */
@Composable
internal fun StartView(week: Boolean, viewModel: CalendarViewModel) {
    val view = if (week) CalendarView.WEEK else CalendarView.THREE_DAYS
    LaunchedEffect(view) { viewModel.setDefaultView(view) }
}

/** The grid, with the editor or else the quick card at its side. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun Beside(
    editor: (@Composable (Modifier) -> Unit)?,
    quick: QuickCards?,
    today: LocalDate?,
    onOpenTask: (String) -> Unit,
    pane: @Composable (Modifier) -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        ProvideTaskChecks(onOpenTask) { pane(Modifier.weight(1f).fillMaxHeight()) }
        if (editor != null) {
            Box(Modifier.width(SIDE_EDITOR_WIDTH).fillMaxHeight()) { editor(Modifier) }
        } else if (quick?.isOpen == true) {
            BackHandler(onBack = quick::close)
            quick.Panel(today, Modifier.width(SIDE_QUICK_WIDTH).fillMaxHeight())
        }
    }
}

internal fun gridClicks(
    quick: QuickCards,
    openFull: (CalendarItem) -> Unit,
    newEvent: () -> Unit,
) = GridClicks(
    onItem = { item -> quick.withTask(item) { real -> quick.open(real) { openFull(real) } } },
    onNew = { start -> if (start == null) newEvent() else quick.create(start, null) },
    onRange = quick::create,
)

/** What the grid does when something on it is touched. */
internal class GridClicks(
    val onItem: (CalendarItem) -> Unit,
    val onNew: (LocalDateTime?) -> Unit,
    val onRange: (LocalDateTime, LocalDateTime) -> Unit,
)
