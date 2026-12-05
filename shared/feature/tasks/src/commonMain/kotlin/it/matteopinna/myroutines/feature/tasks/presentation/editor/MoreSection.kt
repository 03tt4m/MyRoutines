package it.matteopinna.myroutines.feature.tasks.presentation.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon_days
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon_hint
import it.matteopinna.myroutines.feature.tasks.resources.repeat_horizon_none
import it.matteopinna.myroutines.feature.tasks.resources.repeat_keep
import it.matteopinna.myroutines.feature.tasks.resources.repeat_keep_all
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed_hint
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed_keep
import it.matteopinna.myroutines.feature.tasks.resources.repeat_missed_skip
import it.matteopinna.myroutines.feature.tasks.resources.repeat_more
import org.jetbrains.compose.resources.stringResource

/** The less common choices, folded until asked for. */
@Composable
internal fun MoreSection(
    rule: RecurrenceRule,
    showMore: Boolean,
    onToggle: () -> Unit,
    onRule: (RecurrenceRule) -> Unit,
) {
    TextButton(onClick = onToggle) {
        Text(stringResource(Res.string.repeat_more))
        Icon(
            if (showMore) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
        )
    }
    if (showMore) {
        if (rule.anchor == RepeatAnchor.SCHEDULE) {
            Labeled(stringResource(Res.string.repeat_horizon)) {
                ChipChoice(
                    options = HORIZON_CHOICES,
                    selected = rule.horizonDays,
                    label = {
                        if (it ==
                            0
                        ) {
                            stringResource(Res.string.repeat_horizon_none)
                        } else {
                            stringResource(Res.string.repeat_horizon_days, it)
                        }
                    },
                    onSelected = { onRule(rule.copy(horizonDays = it)) },
                )
                RecurrenceHint(stringResource(Res.string.repeat_horizon_hint))
            }
            Labeled(stringResource(Res.string.repeat_missed)) {
                Segmented(
                    options = MissedOccurrences.entries,
                    selected = rule.missed,
                    label = {
                        stringResource(
                            if (it ==
                                MissedOccurrences.KEEP
                            ) {
                                Res.string.repeat_missed_keep
                            } else {
                                Res.string.repeat_missed_skip
                            },
                        )
                    },
                    onSelected = { onRule(rule.copy(missed = it)) },
                )
                RecurrenceHint(stringResource(Res.string.repeat_missed_hint))
            }
        }
        Labeled(stringResource(Res.string.repeat_keep)) {
            ChipChoice(
                options = KEEP_CHOICES,
                selected = rule.keepDays,
                label = {
                    if (it ==
                        null
                    ) {
                        stringResource(Res.string.repeat_keep_all)
                    } else {
                        stringResource(Res.string.repeat_horizon_days, it)
                    }
                },
                onSelected = { onRule(rule.copy(keepDays = it)) },
            )
        }
    }
}
