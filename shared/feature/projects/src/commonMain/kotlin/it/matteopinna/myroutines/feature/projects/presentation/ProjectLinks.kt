package it.matteopinna.myroutines.feature.projects.presentation

/** Where the project page leads outside the project area: the shell opens those screens. */
internal class ProjectLinks(
    val onOpenInTasks: (String) -> Unit,
    val onOpenRoutines: () -> Unit,
    val onOpenChecklist: (String) -> Unit,
    val onOpenGoals: () -> Unit,
    val onAttachFile: suspend (projectId: String, projectName: String) -> ProjectAttachment,
)
