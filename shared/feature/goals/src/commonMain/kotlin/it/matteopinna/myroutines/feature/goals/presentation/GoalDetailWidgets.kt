package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.goals.domain.GoalEvent
import it.matteopinna.myroutines.feature.goals.domain.GoalLink
import it.matteopinna.myroutines.feature.goals.domain.GoalStatus
import it.matteopinna.myroutines.feature.goals.domain.GoalWidget

/** One block of the goal page, as chosen in its dashboard. */
@Composable
internal fun GoalWidgetSection(
    widget: GoalWidget,
    status: GoalStatus,
    links: List<GoalLink>,
    history: List<GoalEvent>,
    viewModel: GoalDetailViewModel,
    onOpenGoal: (String) -> Unit,
    onDialog: (DetailDialog) -> Unit,
) {
    val goal = status.goal
    val today = viewModel.today
    when (widget) {
        GoalWidget.SUBGOALS -> {
            SubgoalsSection(status, today, onOpenGoal)
        }

        GoalWidget.FORECAST -> {
            ForecastSection(status, today)
        }

        GoalWidget.TREND -> {
            TrendSection(status)
        }

        GoalWidget.PERIODS -> {
            PeriodsSection(status, today)
        }

        GoalWidget.MILESTONES -> {
            MilestonesSection(
                status = status,
                today = today,
                onAdd = { onDialog(DetailDialog.AddMilestone) },
                onToggle = { viewModel.toggleMilestone(it.milestone) },
                onDelete = { viewModel.deleteMilestone(it.milestone) },
            )
        }

        GoalWidget.LINKS -> {
            LinksSection(links, onAdd = { onDialog(DetailDialog.AddLink) }, onRemove = viewModel::removeLink)
        }

        GoalWidget.ENTRIES -> {
            EntriesSection(
                status,
                today,
                onAdd = { onDialog(DetailDialog.AddEntry) },
                onDelete = viewModel::deleteEntry,
            )
        }

        GoalWidget.EVENTS -> {
            EventsSection(goal, history, today)
        }

        GoalWidget.NOTES -> {
            NotesSection(goal)
        }

        GoalWidget.PACE -> {
            PaceSection(status, today)
        }

        GoalWidget.LEVELS -> {
            LevelsSection(status)
        }
    }
}
