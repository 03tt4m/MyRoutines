package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.tasks_search_placeholder
import org.jetbrains.compose.resources.stringResource

/** The tasks whose title, notes, tag or project contain every word of [query] ("#tag" matches tags). */
internal fun TasksUiState.matching(query: String): TasksUiState {
    val words =
        query
            .trim()
            .lowercase()
            .split(" ")
            .filter { it.isNotEmpty() }
    if (words.isEmpty()) return this

    fun Task.matches(word: String): Boolean {
        val tag = word.removePrefix("#")
        return if (word.startsWith("#")) {
            tags.any { it.name.lowercase().contains(tag) }
        } else {
            title.lowercase().contains(word) ||
                notes.lowercase().contains(word) ||
                tags.any { it.name.lowercase().contains(word) } ||
                projectId?.let { projectNames[it]?.name?.lowercase()?.contains(word) } == true
        }
    }
    return copy(
        groups =
            groups
                .map { group -> group.copy(tasks = group.tasks.filter { task -> words.all { task.matches(it) } }) }
                .filter { it.tasks.isNotEmpty() },
    )
}

/** Search field of the filter card. */
@Composable
internal fun TaskSearchField(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = androidx.compose.material3.MaterialTheme.shapes.small,
        placeholder = { Text(stringResource(Res.string.tasks_search_placeholder)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
    )
}
