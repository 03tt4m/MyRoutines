package it.matteopinna.myroutines.feature.tasks.presentation.tasks

import it.matteopinna.myroutines.feature.tasks.domain.GroupKey
import it.matteopinna.myroutines.feature.tasks.domain.Task

/** Callbacks of a card on the board, the same as a row of the list plus the move. */
internal class BoardActions(
    val onToggle: (Task) -> Unit,
    val onOpen: (Task) -> Unit,
    val onPick: (Task) -> Unit,
    val onDelete: (Task) -> Unit,
    val onMove: (Task, GroupKey) -> Unit,
)
