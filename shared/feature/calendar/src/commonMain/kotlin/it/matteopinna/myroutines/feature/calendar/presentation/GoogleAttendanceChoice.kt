package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.calendar.data.GoogleAttendance
import it.matteopinna.myroutines.feature.calendar.domain.Presence
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** "Partecipo / non partecipo" of a Google event: saved at once, in the app only. */
@Composable
internal fun GoogleAttendanceChoice(event: ProjectCalendarEventReference) {
    val attendance = koinInject<GoogleAttendance>()
    val choices by remember(attendance) { attendance.observe() }.collectAsState(emptyMap())
    val scope = rememberCoroutineScope()
    PresenceSelector(choices[event.encode()] ?: Presence.PRESENT) { presence ->
        scope.launch { attendance.set(event, presence) }
    }
}
