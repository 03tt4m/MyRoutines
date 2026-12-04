package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import kotlinx.datetime.LocalDate

internal enum class EndKind { NEVER, DATE, COUNT }

/** The rule as the dialog stands: text fields read back, choices that no longer apply dropped. */
internal fun ruleFromForm(
    rule: RecurrenceRule,
    intervalText: String,
    countText: String,
    end: EndKind,
    start: LocalDate,
): RecurrenceRule =
    rule.copy(
        interval = intervalText.toIntOrNull() ?: 0,
        until = rule.until.takeIf { end == EndKind.DATE },
        // The weekday choices are shown only for calendar rules and only those [start] allows.
        monthlyBy =
            rule.monthlyBy.takeIf {
                rule.frequency == RepeatFrequency.MONTHLY &&
                    rule.anchor == RepeatAnchor.SCHEDULE &&
                    it in monthlyChoices(start)
            } ?: MonthlyBy.DAY,
        maxCount = countText.toIntOrNull().takeIf { end == EndKind.COUNT } ?: if (end == EndKind.COUNT) 0 else null,
    )
