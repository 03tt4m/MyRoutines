package it.matteopinna.myroutines.sync.calendar

import it.matteopinna.myroutines.sync.remote.CloudException

/** Brings the copies on Google in line with what the app wants them to be, one copy at a time. */
internal class CopyReconciler(
    private val api: GoogleCalendarApi,
    private val links: CopyLinks,
) {
    /** Brings one copy in line with [copy]: written, moved, removed or left as it is. Adds the outcome to [report]. */
    suspend fun reconcile(
        report: CopyReport,
        key: String,
        copy: EventCopy?,
        googleId: String?,
        current: String?,
        currentHash: String?,
        target: String,
        writable: Set<String>,
    ): CopyReport =
        when {
            copy != null && current == target && currentHash == copy.hash -> {
                report
            }

            copy != null -> {
                val id = requireNotNull(googleId)
                tryOn(report, key) {
                    if (current != null && current != target && current in writable) {
                        api.delete(current, id, notifyGuests = false)
                    }
                    api.upsert(target, id, copy.body)
                    links.save(key, target, copy.hash)
                    report.copy(copied = report.copied + 1)
                }
            }

            current != null -> {
                tryOn(report, key) {
                    links.remove(key, current, writable)
                    report.copy(removed = report.removed + 1)
                }
            }

            else -> {
                report
            }
        }

    /** Google refusing one event (400, 403) skips it for this pass; anything else stops the pass. */
    suspend fun tryOn(report: CopyReport, key: String, action: suspend () -> CopyReport): CopyReport =
        try {
            action()
        } catch (error: CloudException.Server) {
            if (error.status != HTTP_BAD_REQUEST && error.status != HTTP_FORBIDDEN) throw error
            report.copy(refused = report.refused + 1, refusals = report.refusals + "$key: ${error.status}")
        }

    private companion object {
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_FORBIDDEN = 403
    }
}
