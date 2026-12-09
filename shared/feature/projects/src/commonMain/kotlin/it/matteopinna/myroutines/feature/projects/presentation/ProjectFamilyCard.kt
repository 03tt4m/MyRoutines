package it.matteopinna.myroutines.feature.projects.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.feature.projects.domain.FamilyTasks
import it.matteopinna.myroutines.feature.projects.domain.ProjectFamily
import it.matteopinna.myroutines.feature.projects.resources.Res
import it.matteopinna.myroutines.feature.projects.resources.family_hide_tasks
import it.matteopinna.myroutines.feature.projects.resources.family_show_tasks
import it.matteopinna.myroutines.feature.projects.resources.family_subprojects_closed
import it.matteopinna.myroutines.feature.projects.resources.family_title
import it.matteopinna.myroutines.feature.projects.resources.progress_of
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.presentation.editor.EditorCard
import org.jetbrains.compose.resources.stringResource

/** Totals of the project and its sub-projects, with their tasks one tap away. */
@Composable
internal fun ProjectFamilyCard(family: ProjectFamily, onOpenTask: (String) -> Unit) {
    var showTasks by rememberSaveable { mutableStateOf(false) }
    SectionHeader(stringResource(Res.string.family_title))
    EditorCard {
        val total = family.open + family.done
        Text(
            stringResource(Res.string.family_subprojects_closed, family.closedSubprojects, family.subprojects),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (total > 0) {
            Text(
                stringResource(Res.string.progress_of, family.done, total),
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(progress = { family.done.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { showTasks = !showTasks }) {
                Text(stringResource(if (showTasks) Res.string.family_hide_tasks else Res.string.family_show_tasks))
            }
        }
        if (showTasks) {
            family.groups.filter { it.open.isNotEmpty() || it.done.isNotEmpty() }.forEach {
                FamilyGroup(it, onOpenTask)
            }
        }
    }
}

@Composable
private fun FamilyGroup(group: FamilyTasks, onOpenTask: (String) -> Unit) {
    Text(
        group.project.name,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    group.open.forEach { FamilyTask(it, done = false, onOpenTask) }
    group.done.forEach { FamilyTask(it, done = true, onOpenTask) }
}

@Composable
private fun FamilyTask(
    task: Task,
    done: Boolean,
    onOpenTask: (String) -> Unit,
) {
    Text(
        task.title,
        style = MaterialTheme.typography.bodyMedium,
        textDecoration = if (done) TextDecoration.LineThrough else null,
        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clickable(role = Role.Button) { onOpenTask(task.id) }
                .padding(vertical = 8.dp),
    )
}
