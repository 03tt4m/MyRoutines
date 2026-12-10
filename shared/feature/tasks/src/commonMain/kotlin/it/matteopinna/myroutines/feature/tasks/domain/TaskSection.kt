package it.matteopinna.myroutines.feature.tasks.domain

/** The groups of the list; waiting, blocked, completed, cancelled and archived tasks each have their own. */
enum class TaskSection { TO_REVIEW, OVERDUE, TODAY, ASAP, UPCOMING, NO_DATE, ON_HOLD, COMPLETED, CANCELLED, ARCHIVED }
