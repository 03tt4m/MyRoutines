package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.calendar.domain.CalendarFeed
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.ItemRef
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.close
import it.matteopinna.myroutines.feature.calendar.resources.commitments_empty
import it.matteopinna.myroutines.feature.calendar.resources.commitments_title
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

private const val COMMITMENT_DAYS = 30

/** One entry per commitment, even when it spans days; converted ones are already out of the feed. */
internal fun upcomingCommitments(feed: CalendarFeed, today: LocalDate, zone: TimeZone): Flow<List<CalendarItem>> =
    feed.observe(today, today.plus(COMMITMENT_DAYS, DateTimeUnit.DAY), zone).map { items ->
        items.filter { it.ref is ItemRef.Google }.distinctBy { it.ref }.sortedBy { it.start }
    }

/** Opening one offers to turn it into a task or link it to a project; leaving it alone keeps it a commitment. */
@Composable
internal fun CommitmentsDialog(items: List<CalendarItem>, onOpen: (CalendarItem) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.commitments_title)) },
        text = {
            if (items.isEmpty()) {
                Text(stringResource(Res.string.commitments_empty))
            } else {
                LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    items(items, key = { it.key }) { item ->
                        TextButton(onClick = { onOpen(item) }, modifier = Modifier.fillMaxWidth()) {
                            val time = if (item.allDay) "" else " ${item.start.time}"
                            Text("${item.start.date}$time · ${item.title}", Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.close)) } },
    )
}
