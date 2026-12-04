package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate

/**
 * Outcome: measurements taken by hand, from the start value towards the target, up or down. Progress is the
 * distance covered, so pace, forecast and risk work as for the other kinds; a step back counts as negative.
 */
internal fun evaluateOutcome(data: GoalData, today: LocalDate): GoalStatus {
    val goal = data.goal
    val start = goal.startValue ?: goal.levels.target
    val direction = if (goal.levels.target < start) -1.0 else 1.0
    val distance = kotlin.math.abs(goal.levels.target - start)
    val measurements = data.entries.filter { it.day <= today }.sortedBy { it.day }
    val daily = mutableMapOf<LocalDate, Double>()
    var previous = 0.0
    measurements.forEach { entry ->
        val progress = (entry.amount - start) * direction
        daily[entry.day] = (daily[entry.day] ?: 0.0) + progress - previous
        previous = progress
    }
    val value = previous.coerceAtLeast(0.0)
    // From here on the goal is measured in distance covered: 80 kg towards 75 kg is a target of 5.
    val levels = Levels(null, distance, null)
    val asDistance =
        data.copy(
            goal = goal.copy(levels = levels),
            milestones =
                data.milestones.map { m ->
                    m.copy(threshold = m.threshold?.let { (it - start) * direction })
                },
        )
    val window = goal.windowAt(today)
    val lastActive = measurements.lastOrNull()?.day
    val forecast =
        if (goal.state ==
            GoalState.ACTIVE
        ) {
            forecast(asDistance.goal, window, daily, value, today, emptyList())
        } else {
            null
        }
    val risk = risk(asDistance, window, value, forecast, emptyList(), lastActive, today)
    return GoalStatus(
        data = data,
        window = window,
        value = value,
        reached = GoalEvaluator.reachedLevel(levels, value),
        trend = GoalEvaluator.trend(window, daily, today),
        forecast = forecast,
        // A lower target would be a distance, not a value the user picked: only real changes are proposed.
        risk = risk.copy(proposals = risk.proposals.filter { it !is Proposal.LowerTarget }),
        history = emptyList(),
        milestones =
            GoalEvaluator.milestones(asDistance, daily, value, today).map {
                it.copy(
                    milestone =
                        data.milestones.first { m ->
                            m.id ==
                                it.milestone.id
                        },
                )
            },
        lastActive = lastActive,
        levels = levels,
        measured = measurements.lastOrNull()?.amount,
    )
}
