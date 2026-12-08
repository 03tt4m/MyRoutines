package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * Turns linked activity, completed tasks and manual entries into progress, forecast and risk (spec §9).
 * Pure: the same data and day always give the same answer.
 */
object GoalEvaluator {
    const val TREND_DAYS = 31
    const val HISTORY_PERIODS = 6

    fun evaluate(data: GoalData, today: LocalDate): GoalStatus {
        evaluateSpecial(data, today)?.let { return it }
        val goal = data.goal
        val window = goal.windowAt(today)
        val daily = dailyAmounts(data)
        val value = valueIn(data, daily, window, today)
        val reached = reachedLevel(goal.levels, value)
        val history =
            goal.previousWindows(today, HISTORY_PERIODS).map { previous ->
                val periodValue = valueIn(data, daily, previous, previous.end ?: today)
                PeriodResult(previous, periodValue, reachedLevel(goal.levels, periodValue))
            }
        val lastActive =
            daily
                .filterValues { it > 0 }
                .keys
                .filter { it <= today }
                .maxOrNull()
        val forecast =
            if (goal.state == GoalState.ACTIVE && goal.kind != GoalKind.CONSISTENCY) {
                forecast(goal, window, daily, value, today, history)
            } else {
                null
            }
        return GoalStatus(
            data = data,
            window = window,
            value = value,
            reached = reached,
            trend = trend(window, daily, today),
            forecast = forecast,
            risk = risk(data, window, value, forecast, history, lastActive, today),
            history = history,
            milestones = milestones(data, daily, value, today),
            lastActive = lastActive,
        )
    }

    /** The kinds measured their own way. */
    private fun evaluateSpecial(data: GoalData, today: LocalDate): GoalStatus? =
        when (data.goal.kind) {
            GoalKind.COMPOUND -> evaluateCompound(data, today)
            GoalKind.OUTCOME -> evaluateOutcome(data, today)
            GoalKind.RULES -> RulesEvaluator.evaluate(data, today)
            else -> null
        }

    fun reachedLevel(levels: Levels, value: Double): Reached =
        when {
            levels.bonus != null && value >= levels.bonus -> Reached.BONUS
            levels.ideal != null && value >= levels.ideal -> Reached.IDEAL
            value >= levels.target -> Reached.TARGET
            levels.minimum != null && levels.minimum > 0 && value >= levels.minimum -> Reached.MINIMUM
            else -> Reached.NONE
        }

    /** What each day adds, in the goal's measure. Completion counts percent points of the linked tasks. */
    private fun dailyAmounts(data: GoalData): Map<LocalDate, Double> {
        val result = mutableMapOf<LocalDate, Double>()
        (automaticAmounts(data) + data.entries.map { it.day to it.amount }).forEach { (day, amount) ->
            result[day] = (result[day] ?: 0.0) + amount
        }
        return result
    }

    /** What the linked items add on each day, before the entries written by hand. */
    private fun automaticAmounts(data: GoalData): List<Pair<LocalDate, Double>> {
        val facts = data.facts

        fun completions(amount: Double) = facts.tasks.mapNotNull { task -> task.completedOn?.let { it to amount } }

        /** A day counts once, whatever happened in it. */
        fun activeDays() =
            (facts.activity.map { it.day } + facts.tasks.mapNotNull { it.completedOn }).toSet().map { it to 1.0 }

        return when (data.goal.kind) {
            GoalKind.TIME -> facts.activity.map { it.day to it.minutes }
            GoalKind.FREQUENCY, GoalKind.CONSISTENCY -> activeDays()
            GoalKind.QUANTITY -> completions(1.0)
            GoalKind.COMPLETION -> completions(Goal.PERCENT / facts.tasks.size)
            GoalKind.OUTCOME, GoalKind.COMPOUND, GoalKind.RULES -> emptyList()
        }
    }

    private fun valueIn(data: GoalData, daily: Map<LocalDate, Double>, window: GoalWindow, upTo: LocalDate): Double {
        if (data.goal.kind == GoalKind.CONSISTENCY) return streak(daily, window.start, upTo).toDouble()
        if (data.goal.kind == GoalKind.COMPLETION) {
            // Tasks done before the goal started still count: completion is about the whole set.
            val tasks = data.facts.tasks
            val done = if (tasks.isEmpty()) 0.0 else Goal.PERCENT * tasks.count { it.completedOn != null } / tasks.size
            return (done + data.entries.sumOf { it.amount }).coerceIn(0.0, Goal.PERCENT)
        }
        return daily.entries
            .filter { it.key in window && it.key <= upTo }
            .sumOf { it.value }
            .coerceAtLeast(0.0)
    }

    internal fun trend(window: GoalWindow, daily: Map<LocalDate, Double>, today: LocalDate): List<DailyValue> {
        val last = minOf(today, window.end ?: today)
        val days = window.start.daysUntil(last) + 1
        if (days <= 0) return emptyList()
        val first = if (days > TREND_DAYS) last.plus(-(TREND_DAYS - 1), DateTimeUnit.DAY) else window.start
        return (0..first.daysUntil(last)).map { offset ->
            val day = first.plus(offset, DateTimeUnit.DAY)
            DailyValue(day, daily[day] ?: 0.0)
        }
    }

    /**
     * Days in a row with something done, ending on [upTo] or, if that day has nothing yet, on the day before:
     * a streak is not lost until the day is over.
     */
    private fun streak(daily: Map<LocalDate, Double>, from: LocalDate, upTo: LocalDate): Int {
        fun active(day: LocalDate) = day >= from && (daily[day] ?: 0.0) > 0
        var day = if (active(upTo)) upTo else upTo.plus(-1, DateTimeUnit.DAY)
        var count = 0
        while (active(day)) {
            count++
            day = day.plus(-1, DateTimeUnit.DAY)
        }
        return count
    }

    internal fun milestones(
        data: GoalData,
        daily: Map<LocalDate, Double>,
        value: Double,
        today: LocalDate,
    ): List<MilestoneStatus> {
        val goal = data.goal
        val automatic = goal.period == GoalPeriod.NONE
        val cumulative =
            daily.entries
                .filter { it.key >= goal.startDate && it.key <= today }
                .sortedBy { it.key }
                .runningFold(null as Pair<LocalDate, Double>?) { sum, entry ->
                    entry.key to ((sum?.second ?: 0.0) + entry.value)
                }.filterNotNull()
        val byId = data.milestones.associateBy { it.id }

        fun ownReached(milestone: Milestone): Boolean {
            val threshold = milestone.threshold?.takeIf { automatic }
            return if (threshold != null) value >= threshold else milestone.reachedAt != null
        }

        // A predecessor that is gone no longer holds anything back; a loop, from two devices, never opens.
        fun open(milestone: Milestone, seen: Set<String>): Boolean {
            val before = milestone.afterId?.let(byId::get) ?: return true
            return before.id !in seen && ownReached(before) && open(before, seen + milestone.id)
        }
        return data.milestones.map { milestone ->
            val threshold = milestone.threshold?.takeIf { automatic }
            val unlocked = open(milestone, emptySet())
            val reached = unlocked && ownReached(milestone)
            val reachedOn =
                when {
                    !reached -> null
                    threshold != null -> cumulative.firstOrNull { it.second >= threshold }?.first
                    else -> null
                }
            MilestoneStatus(
                milestone = milestone,
                reached = reached,
                reachedOn = reachedOn,
                overdue = !reached && milestone.dueDate != null && milestone.dueDate < today,
                waitingFor =
                    milestone.afterId
                        ?.let(byId::get)
                        ?.title
                        .takeUnless { unlocked },
            )
        }
    }
}
