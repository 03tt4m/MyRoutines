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
class AutomationEngineTest {
    private class TestClock(
        var current: Instant,
    ) : Clock {
        override fun now(): Instant = current
    }

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    private val database = MyRoutinesDatabase(driver)
    private var counter = 0
    private val ids = IdGenerator { "id-${++counter}" }
    private val clock = TestClock(Instant.fromEpochMilliseconds(1_800_000_000_000))
    private val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    private val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    private val repository = SqlAutomationRepository(database, outbox, ids, clock, dispatchers)
    private val zone = ZoneProvider { TimeZone.UTC }
    private val ran = mutableListOf<AutomationAction>()
    private var energy: Energy? = null

    private val handler =
        object : AutomationActionHandler {
            override val types = setOf(AutomationActionType.CREATE_TASK)

            override suspend fun run(action: AutomationAction): Outcome<Unit> {
                ran += action
                return Outcome.Success(Unit)
            }
        }

    private val engine =
        AutomationEngine(
            database = database,
            repository = repository,
            events = AutomationEvents(database, zone),
            handlers = listOf(handler),
            signals =
                object : RuleContextProvider {
                    override fun energy(): Energy? = this@AutomationEngineTest.energy
                },
            center = NotificationCenter(database, ids, clock, dispatchers),
            poster =
                object : NotificationPoster {
                    override suspend fun post(entries: List<NotificationEntry>) = Unit

                    override suspend fun cancel(id: String) = Unit

                    override fun scheduleWake(at: Instant?) = Unit
                },
            outbox = outbox,
            ids = ids,
            clock = clock,
            zones = zone,
            dispatchers = dispatchers,
        )

    private val create = AutomationAction(AutomationActionType.CREATE_TASK, text = "Ripasso")
    private val tell = AutomationAction(AutomationActionType.NOTIFY, text = "Brava")

    private suspend fun rule(
        actions: List<AutomationAction>,
        confirm: Boolean = false,
        conditions: RoutineTrigger = RoutineTrigger(),
        trigger: AutomationTrigger = AutomationTrigger(TriggerType.TASK_COMPLETED),
    ) = (
        repository.save(
            AutomationRule("", "Regola", trigger, conditions, actions, confirm = confirm),
        ) as Outcome.Success
    ).value

    private fun completeATask(at: Instant = clock.current + 1.minutes) {
        database.taskQueries.insert(
            "t1",
            null,
            "Studio",
            "",
            "TODO",
            0,
            0,
            null,
            0,
            null,
            null,
            0,
            null,
            0,
            0,
            null,
            null,
            "TARGET",
            null,
            null,
        )
        database.taskQueries.updateState("COMPLETED", at.toEpochMilliseconds(), 0, "t1")
    }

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
