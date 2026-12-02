package it.matteopinna.myroutines.app.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.designsystem.theme.isDarkAt
import it.matteopinna.myroutines.designsystem.theme.minutesUntilBoundary
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Current minute of the local day. */
private fun currentMinuteOfDay(): Int {
    val local = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    return local.hour * 60 + local.minute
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
    var minute by remember { mutableIntStateOf(currentMinuteOfDay()) }
    LaunchedEffect(lightFromMinute, lightToMinute) {
        while (true) {
            minute = currentMinuteOfDay()
            val waitMinutes = minutesUntilBoundary(minute, lightFromMinute, lightToMinute)
            delay(waitMinutes * 60_000L)
        }
    }
    return isDarkAt(minute, lightFromMinute, lightToMinute)
}
