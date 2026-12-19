package it.matteopinna.myroutines.automation

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** A rule written by a newer version of the app, with what this one cannot read (E-A7-1). */
class UnreadableRuleTest : AutomationEngineTestBase() {
    private suspend fun newerRule(conditions: String, actions: String): String {
        val id = rule(listOf(tell))
        database.automationRuleQueries.selectById(id).executeAsOne().let {
            database.automationRuleQueries.update(
                name = it.name,
                enabled = it.enabled,
                triggerType = it.trigger_type,
                triggerTarget = it.trigger_target,
                triggerMinute = it.trigger_minute,
                triggerDays = it.trigger_days,
                conditions = conditions,
                actions = actions,
                confirm = it.confirm,
                deviceId = it.device_id,
                updatedAt = it.updated_at,
                id = id,
            )
        }
        return id
    }

    @Test
    fun aConditionThisVersionDoesNotKnowStopsTheRuleAndSurvivesASave() =
        runTest {
            val id = newerRule("Zqualcosa", """[{"type":"NOTIFY","text":"Brava"}]""")
            completeATask()
            clock.current += 2.minutes

            assertTrue(engine.pass(clock.current).notifications.isEmpty())

            val rule = repository.rulesNow().single()
            assertTrue(rule.unreadable)
            repository.setEnabled(rule, false)
            assertEquals(
                "Zqualcosa",
                database.automationRuleQueries
                    .selectById(id)
                    .executeAsOne()
                    .conditions,
            )
        }

    @Test
    fun anActionThisVersionDoesNotKnowStopsTheRuleAndSurvivesASave() =
        runTest {
            val actions = """[{"type":"NOTIFY","text":"Brava"},{"type":"FUTURE_THING"}]"""
            val id = newerRule("", actions)
            completeATask()
            clock.current += 2.minutes

            assertTrue(engine.pass(clock.current).notifications.isEmpty())

            repository.setEnabled(repository.rulesNow().single(), false)
            assertEquals(
                actions,
                database.automationRuleQueries
                    .selectById(id)
                    .executeAsOne()
                    .actions,
            )
        }
}
