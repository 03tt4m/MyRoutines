package it.matteopinna.myroutines.app.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.today_past_days
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.shortDateLabel
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.designsystem.component.TextButton
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

/** How many earlier days Today lets you look back at. */
internal const val PAST_DAYS = 7

/** The days before [today] that can be opened, the nearest first. */
internal fun pastDays(today: LocalDate): List<LocalDate> = (1..PAST_DAYS).map { today.minus(DatePeriod(days = it)) }

/** "Giorni scorsi": the last seven days, each opening the Calendar's day view with what happened at its time. */
@Composable
internal fun PastDaysMenu(onOpenDay: (LocalDate) -> Unit) {
    val clock = koinInject<Clock>()
    val zones = koinInject<ZoneProvider>()
    val today = clock.today(zones.current())
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(stringResource(Res.string.today_past_days)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            pastDays(today).forEach { day ->
                DropdownMenuItem(
                    text = { Text(shortDateLabel(day, today)) },
                    onClick = {
                        open = false
                        onOpenDay(day)
                    },
                )
            }
        }
    }
}
