package it.matteopinna.myroutines.feature.projects.presentation

import it.matteopinna.myroutines.core.project.ProjectCalendarEventReference
import it.matteopinna.myroutines.feature.projects.domain.ChecklistChoice
import it.matteopinna.myroutines.feature.projects.domain.ProjectLink
import it.matteopinna.myroutines.feature.projects.domain.RoutineChoice
import it.matteopinna.myroutines.feature.tasks.domain.Label

// What the project page does with links and labels.

/** Adds a link from what the user typed; false (with a message) when the address is not valid. */
fun ProjectEditorViewModel.addLink(title: String, address: String): Boolean = linkActions.addLink(title, address)

/** Changes a link; false (with a message) when the new address is not valid. */
fun ProjectEditorViewModel.updateLink(link: ProjectLink, title: String, address: String?): Boolean =
    linkActions.updateLink(link, title, address)

fun ProjectEditorViewModel.linkRoutine(routine: RoutineChoice) = linkActions.linkRoutine(routine)

fun ProjectEditorViewModel.linkChecklist(checklist: ChecklistChoice) = linkActions.linkChecklist(checklist)

fun ProjectEditorViewModel.removeLink(link: ProjectLink) = linkActions.removeLink(link)

fun ProjectEditorViewModel.linkCalendarEvent(reference: ProjectCalendarEventReference) =
    linkActions.linkCalendarEvent(
        reference,
    )

fun ProjectEditorViewModel.unlinkCalendarEvent(reference: ProjectCalendarEventReference) =
    linkActions
        .unlinkCalendarEvent(
            reference,
        )

fun ProjectEditorViewModel.toggleTag(tag: Label) = tagActions.toggleTag(tag)

/** Links the tag with this name, creating it when it does not exist yet. */
fun ProjectEditorViewModel.addTag(name: String) = tagActions.addTag(name)

/** Creates a category and picks it for the project being edited. */
fun ProjectEditorViewModel.addCategory(name: String) = tagActions.addCategory(name)
