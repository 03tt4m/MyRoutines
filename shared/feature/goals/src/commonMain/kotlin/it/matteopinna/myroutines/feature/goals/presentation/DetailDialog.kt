package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.feature.goals.domain.GoalState
import kotlinx.datetime.LocalDate

internal const val ENTRIES_SHOWN = 20

/** Dialogs the detail can open; one at a time. */
internal sealed interface DetailDialog {
    data class StateReason(
        val state: GoalState,
    ) : DetailDialog

    data class Lower(
        val to: Double,
    ) : DetailDialog

    data class Move(
        val to: LocalDate,
    ) : DetailDialog

    data object Delete : DetailDialog

    data object AddLink : DetailDialog

    data object AddMilestone : DetailDialog

    data object AddEntry : DetailDialog

    data object Customize : DetailDialog
}
