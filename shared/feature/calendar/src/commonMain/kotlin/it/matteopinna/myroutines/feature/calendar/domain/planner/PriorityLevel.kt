package it.matteopinna.myroutines.feature.calendar.domain.planner

private const val LOW_FROM = 1
private const val MEDIUM_FROM = 20
private const val HIGH_FROM = 40
private const val VERY_HIGH_FROM = 70
private const val CRITICAL_FROM = 110

/** The score as the user reads it: the number stays inside, the reasons are shown on request. */
enum class PriorityLevel {
    UNRANKED,
    VERY_LOW,
    LOW,
    MEDIUM,
    HIGH,
    VERY_HIGH,
    CRITICAL,
    ;

    companion object {
        fun of(scored: Scored): PriorityLevel =
            when {
                scored.factors.isEmpty() -> UNRANKED
                scored.score >= CRITICAL_FROM -> CRITICAL
                scored.score >= VERY_HIGH_FROM -> VERY_HIGH
                scored.score >= HIGH_FROM -> HIGH
                scored.score >= MEDIUM_FROM -> MEDIUM
                scored.score >= LOW_FROM -> LOW
                else -> VERY_LOW
            }
    }
}
