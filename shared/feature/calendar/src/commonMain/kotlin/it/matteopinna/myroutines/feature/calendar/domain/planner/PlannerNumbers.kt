package it.matteopinna.myroutines.feature.calendar.domain.planner

// Points given to each reason a task is ranked (spec §7), and the limits of a day's availability.

internal const val OVERDUE_BASE = 60
internal const val OVERDUE_MAX = 100
internal const val OVERDUE_PER_DAY = 5
internal const val DUE_TODAY_POINTS = 50
internal const val SOON_DAYS = 3
internal const val SOON_POINTS = 30
internal const val SOON_STEP = 5
internal const val WEEK_DAYS = 7
internal const val WEEK_POINTS = 10
internal const val HARD_DEADLINE_POINTS = 20
internal const val PLANNED_TODAY_POINTS = 35
internal const val PLANNED_EARLIER_POINTS = 25
internal const val PREFERRED_TODAY_POINTS = 15
internal const val ASAP_POINTS = 30
internal const val POINTS_PER_PRIORITY = 10
internal const val IN_PROGRESS_POINTS = 10
internal const val GOAL_OFF_TRACK_POINTS = 25
internal const val GOAL_AT_RISK_POINTS = 15
internal const val ESSENTIAL_POINTS = 40
internal const val OPTIONAL_PENALTY = -20
internal const val UNBLOCKS_POINTS = 30
internal const val WEIGHT_PARTS = 4

internal const val MIN_CAPACITY = 5
internal const val MAX_CAPACITY = 100
internal const val MAX_BUFFER = 60
internal const val MIN_TASK_MINUTES = 5
internal const val MAX_TASK_MINUTES = 480
internal const val AVAILABILITY_PARTS = 5
internal const val BUFFER_PART = 3
internal const val TASK_PART = 4
