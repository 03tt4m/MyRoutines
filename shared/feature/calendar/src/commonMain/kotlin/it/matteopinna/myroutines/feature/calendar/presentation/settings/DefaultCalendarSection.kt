package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SettingsHeading
import it.matteopinna.myroutines.feature.calendar.data.DefaultCalendarSettings
import it.matteopinna.myroutines.feature.calendar.domain.DefaultCalendar
import it.matteopinna.myroutines.feature.calendar.domain.GoogleEventRepository
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.default_calendar_hint
import it.matteopinna.myroutines.feature.calendar.resources.default_calendar_primary
import it.matteopinna.myroutines.feature.calendar.resources.default_calendar_title
import it.matteopinna.myroutines.feature.calendar.resources.local_calendar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The calendar new events are written to. */
@Composable
internal fun DefaultCalendarSection() {
    val settings = koinInject<DefaultCalendarSettings>()
    val google = koinInject<GoogleEventRepository>()
    val scope = rememberCoroutineScope()
    val calendars by remember(google) { google.observeWritableCalendars() }
        .collectAsStateWithLifecycle(emptyList())
    val chosen by remember(settings) { settings.observe() }.collectAsStateWithLifecycle(DefaultCalendar.Primary)
    val primary = stringResource(Res.string.default_calendar_primary)
    val local = stringResource(Res.string.local_calendar)
    SettingsHeading(stringResource(Res.string.default_calendar_title))
    ChoiceField(
        label = "",
        options =
            listOf(DefaultCalendar.Primary, DefaultCalendar.Local) +
                calendars.map { DefaultCalendar.Google(it.id) },
        selected = chosen,
        optionLabel = { option ->
            when (option) {
                DefaultCalendar.Primary -> primary
                DefaultCalendar.Local -> local
                is DefaultCalendar.Google -> calendars.firstOrNull { it.id == option.id }?.title ?: primary
            }
        },
        onSelected = { scope.launch { settings.set(it) } },
    )
    Hint(stringResource(Res.string.default_calendar_hint))
}
