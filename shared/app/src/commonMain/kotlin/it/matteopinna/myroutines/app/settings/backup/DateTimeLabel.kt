package it.matteopinna.myroutines.app.settings.backup

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.time.ZoneProvider
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import kotlin.time.Instant

@Composable
internal fun dateTimeLabel(epochMillis: Long): String {
    val time = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(koinInject<ZoneProvider>().current())

    fun Int.pad() = toString().padStart(2, '0')
    return "${time.day.pad()}/${time.month.number.pad()}/${time.year} ${time.hour.pad()}:${time.minute.pad()}"
}
