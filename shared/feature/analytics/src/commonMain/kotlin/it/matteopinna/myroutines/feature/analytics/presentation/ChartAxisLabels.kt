package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.size
import it.matteopinna.myroutines.core.time.DAYS_PER_WEEK
import it.matteopinna.myroutines.feature.analytics.domain.Granularity
import it.matteopinna.myroutines.feature.analytics.domain.Timeline

private const val MAX_DAY_LABELS = 8
internal const val HOUR_LABEL_STEP = 6

/** Sparse labels, so they never overlap: a few hours, weekdays or day numbers, months. */
internal fun axisLabels(timeline: Timeline): List<String?> {
    val buckets = timeline.buckets
    val step = (buckets.size + MAX_DAY_LABELS - 1) / MAX_DAY_LABELS
    return buckets.mapIndexed { index, bucket ->
        when (timeline.granularity) {
            Granularity.HOUR -> {
                bucket.hour?.takeIf { it % HOUR_LABEL_STEP == 0 }?.toString()
            }

            Granularity.DAY -> {
                when {
                    buckets.size <= DAYS_PER_WEEK -> bucket.start.dayOfWeek.shortName()
                    index % step == 0 -> bucket.start.day.toString()
                    else -> null
                }
            }

            Granularity.WEEK -> {
                if (index % step == 0) bucket.start.shortLabel() else null
            }

            Granularity.MONTH -> {
                SHORT_MONTHS[bucket.start.month.ordinal]
            }
        }
    }
}
