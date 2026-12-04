package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.tasks.domain.ListSetup
import it.matteopinna.myroutines.feature.tasks.domain.SavedTaskView
import it.matteopinna.myroutines.feature.tasks.domain.remove
import it.matteopinna.myroutines.feature.tasks.domain.restore
import it.matteopinna.myroutines.feature.tasks.domain.save
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_deleted
import it.matteopinna.myroutines.feature.tasks.resources.saved_view_saved
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The saved views of the list: save the setup on screen and delete one, with Annulla. */
internal class SavedViewEditor(
    private val savedViews: SavedViewStore,
    private val ids: IdGenerator,
    private val queue: MessageQueue,
    private val scope: CoroutineScope,
) {
    /** Saves [setup] as [name]; an existing view with that name takes the new setup. */
    fun save(name: String, setup: ListSetup) {
        scope.launch {
            val saved = savedViews.observe().first()
            val updated = saved.save(name, setup, ids::newId)
            if (updated != saved) {
                savedViews.save(updated)
                queue.send(UserMessage(Res.string.saved_view_saved, args = listOf(name.trim())))
            }
        }
    }

    /** Removes a saved view, with Annulla putting it back in its place. */
    fun delete(target: SavedTaskView) {
        scope.launch {
            val saved = savedViews.observe().first()
            val index = saved.indexOfFirst { it.id == target.id }
            if (index < 0) return@launch
            savedViews.save(saved.remove(target.id))
            val undo = {
                scope.launch { savedViews.save(savedViews.observe().first().restore(target, index)) }
                Unit
            }
            queue.send(UserMessage(Res.string.saved_view_deleted, args = listOf(target.name), undo = undo))
        }
    }
}
