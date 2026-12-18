package it.matteopinna.myroutines.automation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.automation.data.SqlAutomationRepository
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.AutomationTrigger
import it.matteopinna.myroutines.automation.domain.RunStatus
import it.matteopinna.myroutines.automation.domain.TriggerType
import it.matteopinna.myroutines.automation.engine.AutomationEngine
import it.matteopinna.myroutines.automation.engine.AutomationEvents
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.id.IdGenerator
import it.matteopinna.myroutines.core.routine.RoutineTrigger
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.database.DeviceIdentityFactory
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.notifications.data.NotificationCenter
import it.matteopinna.myroutines.notifications.domain.NotificationEntry
import it.matteopinna.myroutines.notifications.engine.NotificationPoster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Automation rules that fire at a time or belong to another device (ADR 0023). */
class AutomationEngineTimingTest : AutomationEngineTestBase() {
    @Test
    fun aTimeRuleFiresAfterItsTimeAndNotBefore() =
        runTest {
            val minute = 60 * 6
            rule(listOf(tell), trigger = AutomationTrigger(TriggerType.AT_TIME, minute = minute))
            val noon = (clock.current.toEpochMilliseconds() / DAY_MS + 1) * DAY_MS + minute * MINUTE_MS

            clock.current = Instant.fromEpochMilliseconds(noon - MINUTE_MS)
            val before = engine.pass(clock.current)
            assertTrue(before.notifications.isEmpty())
            assertEquals(Instant.fromEpochMilliseconds(noon), before.nextAt)

            clock.current = Instant.fromEpochMilliseconds(noon + MINUTE_MS)
            assertEquals(1, engine.pass(clock.current).notifications.size)
        }

    @Test
    fun aRuleOfAnotherDeviceDoesNotRunHere() =
        runTest {
            val id = rule(listOf(create))
            database.automationRuleQueries.update(
                "Regola",
                1,
                "TASK_COMPLETED",
                "",
                null,
                127,
                "",
                "[]",
                0,
                "other-device",
                0,
                id,
            )
            completeATask()
            clock.current += 2.minutes

            engine.pass(clock.current)

            assertTrue(ran.isEmpty())
        }

    private companion object {
        const val DAY_MS = 86_400_000L
        const val MINUTE_MS = 60_000L
    }
}
