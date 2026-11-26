package it.matteopinna.myroutines.feature.search.presentation

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/** Something the palette can run: go to a section, start an action. [keywords] extend what the query matches. */
@Immutable
data class Command(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val keywords: List<String> = emptyList(),
    val run: () -> Unit,
)

/** Every word of [query] must appear in the title or in a keyword, in any order. A blank query keeps all. */
fun filterCommands(commands: List<Command>, query: String): List<Command> {
    val words = query.lowercase().split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return commands
    return commands.filter { command ->
        val haystack = (listOf(command.title) + command.keywords).joinToString(" ").lowercase()
        words.all { it in haystack }
    }
}
