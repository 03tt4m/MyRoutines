package it.matteopinna.myroutines.feature.projects.domain

/** A routine that can be linked to a project. */
data class RoutineChoice(
    val id: String,
    val title: String,
)

/** A checklist that can be linked to a project. */
data class ChecklistChoice(
    val id: String,
    val title: String,
)
