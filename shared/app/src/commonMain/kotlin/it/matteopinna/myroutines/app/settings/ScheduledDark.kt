package it.matteopinna.myroutines.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.minuteOfDay
import it.matteopinna.myroutines.designsystem.theme.isDarkAt
import it.matteopinna.myroutines.designsystem.theme.minutesUntilBoundary
import kotlinx.coroutines.delay
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import kotlin.time.Clock

/** Current minute of the local day. */
private fun currentMinuteOfDay(
    clock: Clock,
    zones: ZoneProvider,
): Int {
    val local = clock.now().toLocalDateTime(zones.current())
    return local.time.minuteOfDay()
}

/**
 * Whether the "Programmato" theme is dark right now, recomputed at every light/dark boundary so the
 * theme switches by itself while the app is open. [lightFromMinute] and [lightToMinute] are minutes
 * from midnight; light is between them, dark the rest of the day.
 */
@Composable
fun rememberScheduledDark(
    lightFromMinute: Int,
    lightToMinute: Int,
): Boolean {
    val clock = koinInject<Clock>()
    val zones = koinInject<ZoneProvider>()
    var minute by remember { mutableIntStateOf(currentMinuteOfDay(clock, zones)) }
    LaunchedEffect(lightFromMinute, lightToMinute) {
        while (true) {
            minute = currentMinuteOfDay(clock, zones)
            val waitMinutes = minutesUntilBoundary(minute, lightFromMinute, lightToMinute)
            delay(waitMinutes * 60_000L)
        }
    }
    return isDarkAt(minute, lightFromMinute, lightToMinute)
}
