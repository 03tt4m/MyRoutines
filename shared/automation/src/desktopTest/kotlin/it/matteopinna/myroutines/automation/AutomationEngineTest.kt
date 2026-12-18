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

/** Automation rules in the passes of the reminders engine (ADR 0023). */
class AutomationEngineTest : AutomationEngineTestBase() {
    @Test
    fun aCompletedTaskStartsARuleOnceAndNotifies() =
        runTest {
            rule(listOf(tell))
            completeATask()
            clock.current += 2.minutes

            assertEquals(listOf("Brava"), engine.pass(clock.current).notifications.map { it.body })
            assertTrue(engine.pass(clock.current).notifications.isEmpty())
        }

    @Test
    fun aRuleThatChangesDataWaitsForTheUserUnlessItIsTold() =
        runTest {
            rule(listOf(create), confirm = true)
            completeATask()
            clock.current += 2.minutes

            val asked = engine.pass(clock.current)

            assertEquals(1, asked.notifications.size)
            assertTrue(ran.isEmpty())
            val pending = repository.observePending().first().single()
            assertTrue(engine.confirm(pending.id) is Outcome.Success)
            assertEquals(listOf(create), ran)
            assertTrue(repository.observePending().first().isEmpty())
        }

    @Test
    fun withoutConfirmationItRunsAtOnce() =
        runTest {
            rule(listOf(create), confirm = false)
            completeATask()
            clock.current += 2.minutes

            engine.pass(clock.current)
            engine.pass(clock.current)

            assertEquals(listOf(create), ran)
            assertEquals(
                RunStatus.DONE,
                repository
                    .observeRecent()
                    .first()
                    .single()
                    .status,
            )
        }

    @Test
    fun conditionsThatDoNotHoldSkipTheRun() =
        runTest {
            rule(listOf(create), conditions = RoutineTrigger(conditions = listOf(RuleCondition.EnergyIs(Energy.LOW))))
            completeATask()
            clock.current += 2.minutes
            energy = Energy.HIGH

            engine.pass(clock.current)

            assertTrue(ran.isEmpty())
            assertEquals(
                RunStatus.SKIPPED,
                repository
                    .observeRecent()
                    .first()
                    .single()
                    .status,
            )
        }

    @Test
    fun anEventFromBeforeTheRuleWasSetDoesNotStartIt() =
        runTest {
            completeATask(at = clock.current - 5.minutes)
            rule(listOf(tell))
            clock.current += 2.minutes

            assertTrue(engine.pass(clock.current).notifications.isEmpty())
        }
}
