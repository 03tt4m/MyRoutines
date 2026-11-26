package it.matteopinna.myroutines.app.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * History of the sections the user visited. Back returns to the previous one; only from Oggi,
 * the start section, does back leave the app. Each section appears once, so the history never grows unbounded.
 */
@Stable
class BackStack(
    initial: List<Destination> = listOf(START),
) {
    private val entries = mutableStateListOf<Destination>().apply { addAll(initial.ifEmpty { listOf(START) }) }

    val current: Destination get() = entries.last()

    val canGoBack: Boolean get() = entries.size > 1

    fun navigate(destination: Destination) {
        if (destination == current) return
        if (destination == START) {
            entries.retainAll { it == START }
            if (entries.isEmpty()) entries.add(START)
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
        val START = Destination.TODAY

        val Saver: Saver<BackStack, String> =
            listSaver(
                save = { stack -> stack.entries.map { it.name } },
                restore = { names ->
                    BackStack(names.mapNotNull { name -> Destination.entries.firstOrNull { it.name == name } })
                },
            )
    }
}
