package it.matteopinna.myroutines.feature.goals.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class GoalPushesTest {
    private val today = LocalDate(2026, 11, 25)

    private fun status(
        id: String,
        level: RiskLevel,
        tasks: List<LinkedTask>,
        state: GoalState = GoalState.ACTIVE,
        subgoals: List<GoalStatus> = emptyList(),
        kind: GoalKind = GoalKind.TIME,
    ): GoalStatus {
        val goal =
            Goal(
                id,
                id,
                kind,
                Levels(null, 600.0, null),
                LocalDate(2026, 11, 1),
                GoalPeriod.WEEK,
                state = state,
            )
        return GoalEvaluator
            .evaluate(GoalData(goal, GoalFacts(tasks = tasks)), today)
            .copy(risk = Risk(level), subgoals = subgoals)
    }

    private fun open(id: String) = LinkedTask(id, completedOn = null)

    @Test
    fun onlyOpenTasksOfActiveGoalsThatNeedAPush() {
        val pushes =
            GoalPushes.byTask(
                listOf(
                    status("risk", RiskLevel.AT_RISK, listOf(open("a"), LinkedTask("done", today))),
                    status("calm", RiskLevel.ON_TRACK, listOf(open("b"))),
                    status("paused", RiskLevel.OFF_TRACK, listOf(open("c")), GoalState.PAUSED),
                ),
            )
        assertEquals(setOf("a"), pushes.keys)
        assertEquals("risk", pushes.getValue("a").goalId)
    }

    @Test
    fun offTrackGoalWinsOverAtRisk() {
        val pushes =
            GoalPushes.byTask(
                listOf(
                    status("a-risk", RiskLevel.AT_RISK, listOf(open("t"))),
                    status("z-off", RiskLevel.OFF_TRACK, listOf(open("t"))),
                ),
            )
        assertEquals("z-off", pushes.getValue("t").goalId)
        assertEquals(true, pushes.getValue("t").offTrack)
    }

    @Test
    fun subgoalsCountOnTheirOwn() {
        val child = status("child", RiskLevel.OFF_TRACK, listOf(open("s")))
        val parent = status("parent", RiskLevel.ON_TRACK, emptyList(), subgoals = listOf(child))
        assertEquals("child", GoalPushes.byTask(listOf(parent)).getValue("s").goalId)
    }

    @Test
    fun goalsNeedingTimeHaveNoOpenTaskAndGrowWithActivity() {
        val needing =
            GoalPushes.needingTime(
                listOf(
                    status("b-risk", RiskLevel.AT_RISK, emptyList()),
                    status("z-off", RiskLevel.OFF_TRACK, listOf(LinkedTask("done", today))),
                    status("a-with-task", RiskLevel.OFF_TRACK, listOf(open("t"))),
                    status("calm", RiskLevel.ON_TRACK, emptyList()),
                    status("paused", RiskLevel.OFF_TRACK, emptyList(), GoalState.PAUSED),
                    status("count", RiskLevel.OFF_TRACK, emptyList(), kind = GoalKind.QUANTITY),
                ),
            )
        assertEquals(listOf("z-off", "b-risk"), needing.map { it.goalId })
    }
}
