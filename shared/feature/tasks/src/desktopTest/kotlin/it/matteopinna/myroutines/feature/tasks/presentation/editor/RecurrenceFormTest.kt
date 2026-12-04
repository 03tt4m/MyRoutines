package it.matteopinna.myroutines.feature.tasks.presentation.editor

import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecurrenceFormTest {
    private val start = LocalDate(2027, 1, 15)

    @Test
    fun emptyFieldsBecomeZeroSoThatSavingIsRefused() {
        val rule = ruleFromForm(RecurrenceRule(), "", "", EndKind.COUNT, start)

        assertEquals(0, rule.interval)
        assertEquals(0, rule.maxCount)
    }

    @Test
    fun onlyTheChosenEndIsKept() {
        val form = RecurrenceRule(until = LocalDate(2027, 3, 1))

        val never = ruleFromForm(form, "2", "10", EndKind.NEVER, start)
        assertEquals(2, never.interval)
        assertNull(never.until)
        assertNull(never.maxCount)
        assertEquals(form.until, ruleFromForm(form, "1", "10", EndKind.DATE, start).until)
        assertEquals(10, ruleFromForm(form, "1", "10", EndKind.COUNT, start).maxCount)
    }

    @Test
    fun aMonthlyWeekdayChoiceSurvivesOnlyForMonthlyCalendarRules() {
        val allowed = monthlyChoices(start).first { it != MonthlyBy.DAY }
        val monthly = RecurrenceRule(RepeatFrequency.MONTHLY, monthlyBy = allowed)

        assertEquals(allowed, ruleFromForm(monthly, "1", "", EndKind.NEVER, start).monthlyBy)
        val weekly = monthly.copy(frequency = RepeatFrequency.WEEKLY)
        assertEquals(MonthlyBy.DAY, ruleFromForm(weekly, "1", "", EndKind.NEVER, start).monthlyBy)
        val afterCompletion = monthly.copy(anchor = RepeatAnchor.COMPLETION)
        assertEquals(MonthlyBy.DAY, ruleFromForm(afterCompletion, "1", "", EndKind.NEVER, start).monthlyBy)
    }
}
