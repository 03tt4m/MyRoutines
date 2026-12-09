package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.calendar.ItemCalendarChoice
import it.matteopinna.myroutines.designsystem.component.TextButton
import kotlinx.coroutines.launch

/** Which Google calendar gets the copy of one item; nothing is shown when no calendar can be written. */
@Composable
fun ItemCalendarPicker(itemId: String, choice: ItemCalendarChoice, label: String, automatic: String) {
    val calendars by remember(choice) { choice.observeCalendars() }.collectAsState(emptyList())
    val chosen by remember(choice, itemId) { choice.observeChoice(itemId) }.collectAsState(null)
    if (itemId.isBlank() || calendars.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val select: (String?) -> Unit = { calendarId ->
        open = false
        scope.launch { choice.choose(itemId, calendarId) }
    }
    Box {
        TextButton(onClick = { open = true }) {
            Text("$label: ${calendars.firstOrNull { it.id == chosen }?.title ?: automatic}")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(automatic) }, onClick = { select(null) })
            calendars.forEach { calendar ->
                DropdownMenuItem(text = { Text(calendar.title) }, onClick = { select(calendar.id) })
            }
        }
    }
}
