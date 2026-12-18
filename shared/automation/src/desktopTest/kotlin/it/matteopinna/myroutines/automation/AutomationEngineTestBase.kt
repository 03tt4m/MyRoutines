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

/** The engine, its in-memory database and the helpers shared by the automation engine tests. */
abstract class AutomationEngineTestBase {
    protected class TestClock(
        var current: Instant,
    ) : Clock {
        override fun now(): Instant = current
    }

    protected val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema)
    protected val database = MyRoutinesDatabase(driver)
    protected var counter = 0
    protected val ids = IdGenerator { "id-${++counter}" }
    protected val clock = TestClock(Instant.fromEpochMilliseconds(1_800_000_000_000))
    protected val dispatchers = AppDispatchers(Dispatchers.Unconfined, Dispatchers.Unconfined, Dispatchers.Unconfined)
    protected val outbox = DeviceIdentityFactory.outbox(database, ids, clock)
    protected val repository = SqlAutomationRepository(database, outbox, ids, clock, dispatchers)
    protected val zone = ZoneProvider { TimeZone.UTC }
    protected val ran = mutableListOf<AutomationAction>()
    protected var energy: Energy? = null

    protected val handler =
        object : AutomationActionHandler {
            override val types = setOf(AutomationActionType.CREATE_TASK)

            override suspend fun run(action: AutomationAction): Outcome<Unit> {
                ran += action
                return Outcome.Success(Unit)
            }
        }

    protected val engine =
        AutomationEngine(
            database = database,
            repository = repository,
            events = AutomationEvents(database, zone),
            handlers = listOf(handler),
            signals =
                object : RuleContextProvider {
                    override fun energy(): Energy? = this@AutomationEngineTestBase.energy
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

    protected val create = AutomationAction(AutomationActionType.CREATE_TASK, text = "Ripasso")
    protected val tell = AutomationAction(AutomationActionType.NOTIFY, text = "Brava")

    protected suspend fun rule(
        actions: List<AutomationAction>,
        confirm: Boolean = false,
        conditions: RoutineTrigger = RoutineTrigger(),
        trigger: AutomationTrigger = AutomationTrigger(TriggerType.TASK_COMPLETED),
    ) = (
        repository.save(
            AutomationRule("", "Regola", trigger, conditions, actions, confirm = confirm),
        ) as Outcome.Success
    ).value

    protected fun completeATask(at: Instant = clock.current + 1.minutes) {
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
}
