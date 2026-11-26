package it.matteopinna.myroutines.app.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * History of the sections the user visited. Back returns to the previous one; only from [start]
 * (Oggi or Planner, chosen in settings) does back leave the app. Each section appears once, so the history never grows unbounded.
 */
@Stable
class BackStack(
    val start: Destination = Destination.TODAY,
    initial: List<Destination> = listOf(start),
) {
    private val entries = mutableStateListOf<Destination>().apply { addAll(initial.ifEmpty { listOf(start) }) }

    val current: Destination get() = entries.last()

    val canGoBack: Boolean get() = entries.size > 1

    fun navigate(destination: Destination) {
        if (destination == current) return
        if (destination == start) {
            entries.retainAll { it == start }
            if (entries.isEmpty()) entries.add(start)
            return
        }
        entries.remove(destination)
        entries.add(destination)
    }

    /** Returns false when there is nowhere to go back to, so the platform can close the app. */
    fun goBack(): Boolean {
        if (!canGoBack) return false
        entries.removeAt(entries.lastIndex)
        return true
    }

    companion object {
        /** Saved as the start section followed by the history. */
        val Saver: Saver<BackStack, Any> =
            listSaver(
                save = { stack -> listOf(stack.start.name) + stack.entries.map { it.name } },
                restore = { names ->
                    val all = names.mapNotNull { name -> Destination.entries.firstOrNull { it.name == name } }
                    BackStack(start = all.firstOrNull() ?: Destination.TODAY, initial = all.drop(1))
                },
            )
    }
}
