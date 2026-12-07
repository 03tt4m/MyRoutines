package it.matteopinna.myroutines.automation.engine

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import it.matteopinna.myroutines.automation.domain.AutomationRule
import it.matteopinna.myroutines.automation.domain.AutomationTrigger
import it.matteopinna.myroutines.automation.domain.RuleProblem
import it.matteopinna.myroutines.automation.domain.TriggerType
import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.rule.EventStart
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import kotlinx.datetime.TimeZone
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SignalTriggersTest {
    private val now = Instant.fromEpochMilliseconds(1_800_000_000_000)
    private var places = emptySet<String>()
    private val starts =
        listOf(
            EventStart("a", "Lezione di analisi", now - 1.hours),
            EventStart("b", "Palestra", now - 1.hours),
            EventStart("c", "Lezione di fisica", now + 3.hours),
        )
    private val events =
        AutomationEvents(
            MyRoutinesDatabase(
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), MyRoutinesDatabase.Schema),
            ),
            ZoneProvider { TimeZone.UTC },
            object : RuleContextProvider {
                override fun places() = this@SignalTriggersTest.places

                override fun eventStarts() = starts
            },
        )

    private fun rule(type: TriggerType, target: String) =
        AutomationRule(
            "r",
            "Regola",
            AutomationTrigger(type, target),
            actions = listOf(AutomationAction(AutomationActionType.NOTIFY, text = "Ciao")),
        )

    @Test
    fun anEventRuleSeesStartedEventsWithTheWordAndWakesForTheNext() {
        val rule = rule(TriggerType.EVENT_STARTED, "lezione")
        assertEquals(listOf("Lezione di analisi"), events.between(rule, now - 1.days, now).map { it.title })
        assertEquals(now + 3.hours, events.nextTime(rule, now))
        assertEquals(2, events.between(rule(TriggerType.EVENT_STARTED, ""), now - 1.days, now).size)
    }

    @Test
    fun aPlaceRuleRunsOnlyWhileThePlaceIsMarkedOncePerDay() {
        val rule = rule(TriggerType.PLACE_SELECTED, "GYM")
        assertEquals(emptyList(), events.between(rule, now - 1.days, now))
        places = setOf("GYM")
        val first = events.between(rule, now - 1.days, now).single()
        assertEquals(first.key, events.between(rule, now - 1.days, now + 1.hours).single().key)
        assertNull(events.nextTime(rule, now))
        assertEquals(RuleProblem.NO_PLACE, rule(TriggerType.PLACE_SELECTED, "").problem())
    }
}
