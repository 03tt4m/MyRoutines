package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.designsystem.component.ChoiceField
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.RuleMetric
import it.matteopinna.myroutines.feature.goals.domain.RuleNode
import it.matteopinna.myroutines.feature.goals.domain.RuleSpan
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.rules_add
import it.matteopinna.myroutines.feature.goals.resources.rules_add_group
import it.matteopinna.myroutines.feature.goals.resources.rules_all
import it.matteopinna.myroutines.feature.goals.resources.rules_any
import it.matteopinna.myroutines.feature.goals.resources.rules_at_least
import it.matteopinna.myroutines.feature.goals.resources.rules_group
import it.matteopinna.myroutines.feature.goals.resources.rules_hint
import it.matteopinna.myroutines.feature.goals.resources.rules_hours
import it.matteopinna.myroutines.feature.goals.resources.rules_less_than
import it.matteopinna.myroutines.feature.goals.resources.rules_minutes
import it.matteopinna.myroutines.feature.goals.resources.rules_remove
import it.matteopinna.myroutines.feature.goals.resources.rules_section
import it.matteopinna.myroutines.feature.goals.resources.rules_value
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60
private const val MAX_DIGITS = 5
private const val MAX_SIDE_BY_SIDE = 4

private val newCondition = RuleNode(metric = RuleMetric.TIME)

/** What a new goal made of conditions starts from. */
internal val defaultRules = RuleNode(children = listOf(newCondition))

/** The conditions of a goal, all in the creation screen: "and" or "or", with one level of subgroups. */
@Composable
internal fun RulesEditor(
    rules: RuleNode,
    onChange: (RuleNode) -> Unit,
) {
    SectionCard(stringResource(Res.string.rules_section)) {
        Hint(stringResource(Res.string.rules_hint))
        GroupEditor(rules, nested = false, onChange)
    }
}

@Composable
private fun GroupEditor(
    group: RuleNode,
    nested: Boolean,
    onChange: (RuleNode) -> Unit,
) {
    if (group.children.size > 1 || nested) {
        Choices(listOf(false, true), group.any, { onChange(group.copy(any = it)) }) { any ->
            stringResource(if (any) Res.string.rules_any else Res.string.rules_all)
        }
    }
    group.children.forEachIndexed { index, child ->
        val replace = { node: RuleNode? ->
            val children = group.children.toMutableList()
            if (node == null) children.removeAt(index) else children[index] = node
            onChange(group.copy(children = children))
        }
        Card {
            if (child.isGroup) {
                SectionHeader(stringResource(Res.string.rules_group))
                GroupEditor(child, nested = true) { replace(it) }
            } else {
                ConditionEditor(child) { replace(it) }
            }
            TextButton(onClick = { replace(null) }) { Text(stringResource(Res.string.rules_remove)) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        TextButton(onClick = { onChange(group.copy(children = group.children + newCondition)) }) {
            Text(stringResource(Res.string.rules_add))
        }
        if (!nested) {
            TextButton(onClick = {
                val subgroup = RuleNode(any = true, children = listOf(newCondition))
                onChange(group.copy(children = group.children + subgroup))
            }) { Text(stringResource(Res.string.rules_add_group)) }
        }
    }
    if (group.children.isEmpty()) group.problem()?.let { ProblemText(stringResource(it.message())) }
}

@Composable
private fun ConditionEditor(
    rule: RuleNode,
    onChange: (RuleNode) -> Unit,
) {
    Choices(RuleMetric.entries, rule.metric ?: RuleMetric.TIME, { metric ->
        // A value typed as time means nothing as a count, so it starts again.
        if (metric != rule.metric) onChange(rule.copy(metric = metric, value = 0))
    }) { stringResource(it.label()) }
    Choices(listOf(false, true), rule.lessThan, { onChange(rule.copy(lessThan = it)) }) { less ->
        stringResource(if (less) Res.string.rules_less_than else Res.string.rules_at_least)
    }
    if (rule.metric == RuleMetric.TIME) {
        val hours = rule.value / MINUTES_PER_HOUR
        val minutes = rule.value % MINUTES_PER_HOUR
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            NumberField(stringResource(Res.string.rules_hours), hours, Modifier.weight(1f)) {
                onChange(rule.copy(value = it * MINUTES_PER_HOUR + minutes))
            }
            NumberField(stringResource(Res.string.rules_minutes), minutes, Modifier.weight(1f)) {
                onChange(rule.copy(value = hours * MINUTES_PER_HOUR + it))
            }
        }
    } else {
        NumberField(stringResource(Res.string.rules_value), rule.value, Modifier.fillMaxWidth()) {
            onChange(rule.copy(value = it))
        }
    }
    Choices(RuleSpan.entries, rule.span, { onChange(rule.copy(span = it)) }) { stringResource(it.label()) }
    rule.problem()?.let { ProblemText(stringResource(it.message())) }
}

@Composable
private fun NumberField(
    label: String,
    value: Int,
    modifier: Modifier,
    onValue: (Int) -> Unit,
) {
    OutlinedTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { text -> onValue(text.filter { it.isDigit() }.take(MAX_DIGITS).toIntOrNull() ?: 0) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier,
    )
}

/** Up to four options side by side, more in a list (the editors' selector rule). */
@Composable
private fun <T : Any> Choices(
    entries: List<T>,
    selected: T,
    onPick: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    if (entries.size > MAX_SIDE_BY_SIDE) {
        ChoiceField("", entries, selected, label, onPick)
    } else {
        val labels = entries.map { label(it) }
        SegmentedPills(
            options = labels,
            selected = entries.indexOf(selected),
            onSelected = { onPick(entries[it]) },
            modifier = Modifier.fillMaxWidth(),
            stretch = true,
        )
    }
}
