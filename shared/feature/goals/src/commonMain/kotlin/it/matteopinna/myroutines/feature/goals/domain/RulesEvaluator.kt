package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** Where one condition stands on its own days. */
data class RuleCheck(
    val rule: RuleNode,
    val value: Int,
    val met: Boolean,
)

/** One day of what feeds a goal with conditions. */
private data class DayTotal(
    val minutes: Int,
    val count: Int,
)

/** Goals made of conditions: pure, like [GoalEvaluator] that calls it. */
internal object RulesEvaluator {
    fun evaluate(data: GoalData, today: LocalDate): GoalStatus {
        val goal = data.goal
        val root = goal.rules ?: RuleNode()
        val days = totals(data)
        val window = goal.windowAt(today)
        val checks = root.conditions().map { check(it, root, days, today) }
        val met = verdict(root, days, today)
        val history =
            goal.previousWindows(today, GoalEvaluator.HISTORY_PERIODS).map { previous ->
                val held = verdict(root, days, previous.end ?: today)
                PeriodResult(previous, if (held) 1.0 else 0.0, if (held) Reached.TARGET else Reached.NONE)
            }
        val share = if (checks.isEmpty()) 0.0 else checks.count { it.met }.toDouble() / checks.size
        val value = if (met) 1.0 else share.coerceAtMost(ALMOST)
        return GoalStatus(
            data = data,
            window = window,
            value = value,
            reached = if (met) Reached.TARGET else Reached.NONE,
            trend = GoalEvaluator.trend(window, days.mapValues { it.value.minutes.toDouble() }, today),
            forecast = null,
            risk = risk(goal, checks, met),
            history = history,
            milestones = GoalEvaluator.milestones(data, emptyMap(), value, today),
            lastActive = days.keys.filter { it <= today }.maxOrNull(),
            levels = Levels(null, 1.0, null),
            checks = checks,
        )
    }

    private fun risk(goal: Goal, checks: List<RuleCheck>, met: Boolean): Risk {
        if (goal.state != GoalState.ACTIVE) return Risk(RiskLevel.INACTIVE)
        val overLimit = checks.any { it.rule.lessThan && !it.met }
        val level =
            when {
                overLimit -> RiskLevel.OFF_TRACK

                // A limit can still be broken before the period ends: it is never "done" early.
                met && checks.none { it.rule.lessThan } -> RiskLevel.DONE

                else -> RiskLevel.ON_TRACK
            }
        return Risk(level)
    }

    /** Daily conditions say when a day counts; with longer ones too, only the longer ones judge the goal. */
    private fun verdict(root: RuleNode, days: Map<LocalDate, DayTotal>, on: LocalDate): Boolean {
        val judged = root.without { it.span == RuleSpan.DAY } ?: root
        return judged.holds { check(it, root, days, on).met }
    }

    private fun check(rule: RuleNode, root: RuleNode, days: Map<LocalDate, DayTotal>, on: LocalDate): RuleCheck {
        val inSpan = days.filterKeys { it >= start(rule.span, on) && it <= on }
        val value =
            when (rule.metric) {
                RuleMetric.TIME -> inSpan.values.sumOf { it.minutes }
                RuleMetric.COUNT -> inSpan.values.sumOf { it.count }
                else -> inSpan.values.count { goodDay(root, it) }
            }
        return RuleCheck(rule, value, if (rule.lessThan) value < rule.value else value >= rule.value)
    }

    /** A day counts when it meets the "at least" daily conditions; without any, when something was done. */
    private fun goodDay(root: RuleNode, total: DayTotal): Boolean {
        val daily = root.without { it.span != RuleSpan.DAY || it.lessThan } ?: return true
        return daily.holds { (if (it.metric == RuleMetric.TIME) total.minutes else total.count) >= it.value }
    }

    private fun start(span: RuleSpan, on: LocalDate): LocalDate =
        when (span) {
            RuleSpan.DAY -> on
            RuleSpan.WEEK -> on.minus(on.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
            RuleSpan.MONTH -> LocalDate(on.year, on.month.number, 1)
            else -> on.plus(1 - span.maxDays, DateTimeUnit.DAY)
        }

    /** Hand entries are minutes; each one, like each logged activity or completed task, is one time. */
    private fun totals(data: GoalData): Map<LocalDate, DayTotal> {
        val activity = data.facts.activity.groupBy { it.day }
        val completed =
            data.facts.tasks
                .mapNotNull { it.completedOn }
                .groupBy { it }
        val entries = data.entries.groupBy { it.day }
        return (activity.keys + completed.keys + entries.keys).associateWith { day ->
            val logged = activity[day].orEmpty()
            val byHand = entries[day].orEmpty()
            DayTotal(
                minutes = (logged.sumOf { it.minutes } + byHand.sumOf { it.amount }).toInt(),
                count = maxOf(logged.size, completed[day].orEmpty().size) + byHand.size,
            )
        }
    }

    private const val ALMOST = 0.99
}
