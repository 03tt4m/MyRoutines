package it.matteopinna.myroutines.feature.routines.data

import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.time.SystemZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.routines.domain.Routine
import it.matteopinna.myroutines.feature.routines.domain.RoutineStep
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes

class SqlRoutineReminderSourceTest : SqlRoutineRepositoriesFixture() {
    @Test
    fun reminderSourceIncludesTriggeredRoutineOnlyWhenDue() =
        runTest {
            val today = clock.today(TimeZone.currentSystemDefault())
            val earlyId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Presto",
                            trigger = RoutineTrigger(conditions = listOf(RuleCondition.AfterTime(LocalTime(0, 0)))),
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value
            val lateId =
                assertIs<Outcome.Success<String>>(
                    routines.save(
                        Routine(
                            id = "",
                            title = "Tardi",
                            trigger =
                                RoutineTrigger(
                                    conditions = listOf(RuleCondition.AfterTime(LocalTime(23, 59))),
                                ),
                            steps = listOf(RoutineStep("new-1", "Passo", minutes = 10)),
                        ),
                    ),
                ).value

            val occurrences =
                RoutineReminderSource(
                    routines,
                    runs,
                    clock,
                    SystemZoneProvider,
                ).occurrences(setOf(earlyId, lateId), today, today)
            assertEquals(listOf("Presto"), occurrences.map { it.title })
        }
}
