package it.matteopinna.myroutines.sync.engine

import it.matteopinna.myroutines.sync.remote.CloudException
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val BASE_RETRY_MS = 60_000L
private const val MAX_RETRY_MS = 30 * 60 * 1000L
private const val MAX_SHIFT = 5

/** The problem the user is told about for a failed pass. */
internal fun syncProblemOf(error: Exception): SyncProblem =
    when (error) {
        is CloudException.Offline -> SyncProblem.OFFLINE
        is CloudException.QuotaExceeded -> SyncProblem.QUOTA
        is CloudException.SignedOut, is CloudException.AccessDenied -> SyncProblem.SIGNED_OUT
        is CloudException.Server -> SyncProblem.SERVER
        is CloudException.WasReset -> SyncProblem.CLOUD_RESET
        else -> SyncProblem.LOCAL
    }

/** How long to wait before trying again after [failures] failures in a row: the wait doubles up to a ceiling. */
internal fun retryDelayMs(failures: Int): Long =
    (BASE_RETRY_MS shl (failures - 1).coerceAtMost(MAX_SHIFT)).coerceAtMost(MAX_RETRY_MS)

/** Firestore free quotas reset at midnight Pacific time. */
internal fun nextQuotaReset(clock: Clock): Long {
    val zone = TimeZone.of("America/Los_Angeles")
    val today = clock.now().toLocalDateTime(zone).date
    return today.plus(DatePeriod(days = 1)).atStartOfDayIn(zone).toEpochMilliseconds()
}
