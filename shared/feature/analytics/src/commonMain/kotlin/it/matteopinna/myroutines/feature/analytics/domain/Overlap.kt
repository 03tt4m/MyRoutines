package it.matteopinna.myroutines.feature.analytics.domain

/**
 * Spec §5 Overlap: counts each moment once. The activity that started first is the main one and keeps its
 * time; one running alongside counts only for the part of its span nobody covered yet (ADR 0038).
 */
object Overlap {
    fun countedOnce(activities: List<ActivityRecord>): List<ActivityRecord> {
        var covered = Long.MIN_VALUE
        val counted =
            activities.sortedWith(compareBy({ it.startMs }, { -it.endMs }, { it.id })).associate { record ->
                val span = record.endMs - record.startMs
                val free = (record.endMs - maxOf(record.startMs, covered)).coerceIn(0, span.coerceAtLeast(0))
                if (span > 0) covered = maxOf(covered, record.endMs)
                record.id to if (span > 0) free.toDouble() / span else 1.0
            }
        return activities.map { record ->
            val share = counted.getValue(record.id)
            if (share >= 1.0) {
                record
            } else {
                record.copy(
                    durationMs = (record.durationMs * share).toLong(),
                    shares = record.shares.map { it.copy(durationMs = (it.durationMs * share).toLong()) },
                )
            }
        }
    }
}
