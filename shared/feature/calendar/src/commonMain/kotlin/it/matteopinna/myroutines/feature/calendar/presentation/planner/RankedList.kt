package it.matteopinna.myroutines.feature.calendar.presentation.planner

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.calendar.domain.planner.ProposedBlock
import it.matteopinna.myroutines.feature.calendar.domain.planner.Scored
import it.matteopinna.myroutines.feature.calendar.domain.planner.movedOrder

/** Where a row sits in its card: the corners are rounded at the ends and a line separates the others. */
internal data class CardPlace(
    val first: Boolean,
    val last: Boolean,
)

/** Both groups as one list, so a priority can be dragged from one into the other. */
internal class RankedList(
    val all: List<Pair<Scored, ProposedBlock?>>,
    val drag: PriorityDrag,
    val state: PlannerUiState,
    val viewModel: PlannerViewModel,
    val actions: PlannerActions,
) {
    private val ids = all.map { it.first.candidate.id }

    fun move(id: String, target: String) = moveTo(ids.indexOf(id), ids.indexOf(target))

    fun step(id: String, by: Int) = moveTo(ids.indexOf(id), ids.indexOf(id) + by)

    private fun moveTo(from: Int, to: Int) {
        if (from == to || from !in ids.indices || to !in ids.indices) return
        val lastPinned = all.indexOfLast { it.first.rank != null }
        viewModel.schedule.arrange(movedOrder(ids, from, to, lastPinned))
    }
}

internal fun LazyListScope.rankedItems(group: List<Pair<Scored, ProposedBlock?>>, list: RankedList) {
    itemsIndexed(group, key = { _, row -> row.first.candidate.id }) { index, (scored, block) ->
        val id = scored.candidate.id
        RankedRow(
            scored = scored,
            block = block,
            late = list.state.late.any { it.id == id },
            card = CardPlace(first = index == 0, last = index == group.lastIndex),
            modifier = Modifier.draggedPriority(id, list.drag),
            handle = { PriorityHandle(id, list.drag, list::move) { list.step(id, it) } },
            // A goal block has no task behind it: nothing to open or to fix at a time.
            onOpen = { if (!scored.candidate.forGoal) list.actions.openTask(id) },
            onConfirm = { if (block != null) list.viewModel.schedule.placeAt(id, block.startMinute) },
            onChooseTime = { list.actions.chooseTime(id) },
            onExclude = { list.viewModel.toggleExcluded(id) },
        )
    }
}
