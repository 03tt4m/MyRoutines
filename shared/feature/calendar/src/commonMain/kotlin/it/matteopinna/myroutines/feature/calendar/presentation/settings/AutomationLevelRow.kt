package it.matteopinna.myroutines.feature.calendar.presentation.settings

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.feature.calendar.domain.planner.PlannerAutomation
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_assisted
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_assisted_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_full
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_full_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_manual
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_manual_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_note
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_semi
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_semi_hint
import it.matteopinna.myroutines.feature.calendar.resources.planner_auto_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AutomationLevelRow(selected: PlannerAutomation, onSelected: (PlannerAutomation) -> Unit) {
    ChoiceField(
        label = stringResource(Res.string.planner_auto_title),
        options = PlannerAutomation.entries,
        selected = selected,
        optionLabel = { stringResource(it.label()) },
        onSelected = onSelected,
    )
    Hint(stringResource(selected.hint()))
    Hint(stringResource(Res.string.planner_auto_note))
}

private fun PlannerAutomation.label() =
    when (this) {
        PlannerAutomation.MANUAL -> Res.string.planner_auto_manual
        PlannerAutomation.ASSISTED -> Res.string.planner_auto_assisted
        PlannerAutomation.SEMI_AUTOMATIC -> Res.string.planner_auto_semi
        PlannerAutomation.AUTOMATIC -> Res.string.planner_auto_full
    }

private fun PlannerAutomation.hint() =
    when (this) {
        PlannerAutomation.MANUAL -> Res.string.planner_auto_manual_hint
        PlannerAutomation.ASSISTED -> Res.string.planner_auto_assisted_hint
        PlannerAutomation.SEMI_AUTOMATIC -> Res.string.planner_auto_semi_hint
        PlannerAutomation.AUTOMATIC -> Res.string.planner_auto_full_hint
    }
