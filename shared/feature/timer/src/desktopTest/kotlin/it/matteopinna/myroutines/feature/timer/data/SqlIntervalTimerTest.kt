package it.matteopinna.myroutines.feature.timer.data

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.feature.timer.domain.ActivityOutcome
import it.matteopinna.myroutines.feature.timer.domain.FocusMode
import it.matteopinna.myroutines.feature.timer.domain.IntervalPlan
import it.matteopinna.myroutines.feature.timer.domain.PlanPhase
import it.matteopinna.myroutines.feature.timer.domain.PresetScheme
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.startRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SqlIntervalTimerTest : SqlTimerRepositoryFixture() {
    private suspend fun builtIn(name: String): TimerPreset = presets.observeAll().first().first { it.name == name }

    private suspend fun startPreset(preset: TimerPreset, title: String = "Corsa") =
        startTimer(preset.startRequest(title, taskId = null, seriesId = "series"))

    private fun planPreset(name: String, plan: IntervalPlan, sound: SoundProfile = SoundProfile.STANDARD) =
        TimerPreset("", name, FocusMode.GYM, 25, 5, 15, 4, plan = plan, sound = sound)

    @Test
    fun builtInIntervalPresetsHaveTheirSchemes() =
        runTest {
            assertEquals(PresetScheme.INTERVALS, builtIn("Intervalli 40/20").scheme)
            assertEquals(PresetScheme.INTERVALS, builtIn("Tabata").scheme)
            assertEquals(PresetScheme.PROGRESSIVE, builtIn("Progressivo").scheme)
            assertEquals(PresetScheme.POMODORO, builtIn("Studio").scheme)
            assertEquals(IntervalPlan(20, 10, 8), builtIn("Tabata").plan)
        }

    @Test
    fun theWholePlanIsOneSessionThatEndsWithItsLastPhase() =
        runTest {
            val preset = builtIn("Intervalli 40/20")
            val id = startPreset(preset)
            val active = timer.observeActive().first()!!
            assertEquals(id, active.id)
            assertEquals(TimerKind.INTERVALS, active.kind)
            assertEquals(preset.plan, active.plan)
            assertEquals(preset.plan!!.total, active.target)

            clock.advance(50.seconds)
            val position = timer.observeActive().first()!!.planPositionAt(clock.now())!!
            assertEquals(PlanPhase.REST, position.segment.phase)
            assertEquals(10.seconds, position.remaining)

            // The app is closed for an hour: the plan ended by itself at its last phase.
            clock.advance(1.hours)
            timer.settle(clock.now())
            assertNull(timer.observeActive().first())
            val entry = dayEntries().single()
            assertEquals(preset.plan!!.total, entry.duration)
            assertEquals(start + preset.plan!!.total, entry.endedAt)
            assertEquals(ActivityOutcome.COMPLETED, entry.outcome)
            assertEquals("Corsa", entry.title)
        }

    @Test
    fun aPauseMovesTheEndOfThePlan() =
        runTest {
            val preset = builtIn("Tabata")
            val id = startPreset(preset)
            clock.advance(20.seconds)
            timer.pause(id)
            clock.advance(5.minutes)
            timer.resume(id)
            clock.advance(preset.plan!!.total - 20.seconds)
            timer.settle(clock.now())

            assertNull(timer.observeActive().first())
            val entry = dayEntries().single()
            assertEquals(preset.plan!!.total, entry.duration)
            assertEquals(5.minutes, entry.pause)
        }

    @Test
    fun stoppingEarlyLogsWhatWasDoneAsPartial() =
        runTest {
            val id = startPreset(builtIn("Progressivo"), title = "")
            clock.advance(100.seconds)
            timer.finish(id)

            val entry = dayEntries().single()
            assertEquals(100.seconds, entry.duration)
            assertEquals(ActivityOutcome.PARTIAL, entry.outcome)
            assertEquals("Progressivo", entry.title)
        }

    @Test
    fun aProgressivePresetStartsAProgressiveTimer() =
        runTest {
            startPreset(builtIn("Progressivo"))
            assertEquals(TimerKind.PROGRESSIVE, timer.observeActive().first()!!.kind)
        }

    @Test
    fun soundProfileIsCopiedToTheSessionAndSurvivesARestart() =
        runTest {
            val saved = presets.save(planPreset("Piano", IntervalPlan(30, 10, 3), SoundProfile.SOFT))
            val preset = presets.get(assertIs<Outcome.Success<String>>(saved).value)
            assertEquals(SoundProfile.SOFT, preset.sound)
            startPreset(preset)

            val reopened = SqlTimerRepository(database, outbox, ledger, presets, ids, clock, dispatchers)
            assertEquals(SoundProfile.SOFT, reopened.observeActive().first()!!.sound)
            // Changing the preset afterwards does not change a timer already started.
            presets.save(preset.copy(sound = SoundProfile.SILENT, plan = IntervalPlan(99, 10, 3)))
            val active = reopened.observeActive().first()!!
            assertEquals(SoundProfile.SOFT, active.sound)
            assertEquals(IntervalPlan(30, 10, 3), active.plan)
        }

    @Test
    fun anInvalidPlanIsRejectedAndNothingIsSaved() =
        runTest {
            val before = presets.observeAll().first().size
            val outcome = presets.save(planPreset("Rotto", IntervalPlan(1, 0, 1)))
            assertIs<AppError.Validation>(assertIs<Outcome.Failure>(outcome).error)
            assertEquals(before, presets.observeAll().first().size)
        }

    @Test
    fun anUnreadablePlanOnARowDoesNotBreakTheTimer() =
        runTest {
            val id = startPreset(builtIn("Tabata"))
            driver.execute(null, "UPDATE timer_session SET plan = 'rotto' WHERE id = '$id'", 0)
            clock.advance(30.seconds)
            val active = timer.observeActive().first()!!
            assertNull(active.plan)
            assertEquals(TimerKind.INTERVALS, active.kind)
            // Without a plan it behaves like a countdown to the stored target.
            assertEquals(active.target!! - 30.seconds, active.remainingAt(clock.now()))
        }

    @Test
    fun newBuiltInsReachADeviceThatHadTheOldOnesButDeletedOnesStayDeleted() =
        runTest {
            val now = clock.now().toEpochMilliseconds()
            TimerPreset.BUILT_IN.filter { it.plan == null }.forEachIndexed { index, preset ->
                database.timerPresetQueries.insertOrIgnore(
                    id = preset.id,
                    name = preset.name,
                    mode = preset.mode.name,
                    work_minutes = preset.workMinutes.toLong(),
                    short_break_minutes = preset.shortBreakMinutes.toLong(),
                    long_break_minutes = preset.longBreakMinutes.toLong(),
                    cycles = preset.cycles.toLong(),
                    auto_start_break = 0L,
                    auto_start_work = 0L,
                    position = index.toLong(),
                    created_at = now,
                    updated_at = now,
                    plan = null,
                    sound_profile = "STANDARD",
                )
            }
            val upgraded = presets.observeAll().first()
            assertEquals(TimerPreset.BUILT_IN.map { it.id }, upgraded.map { it.id })

            val tabata = upgraded.first { it.name == "Tabata" }
            assertIs<Outcome.Success<Unit>>(presets.delete(tabata.id))
            val again = SqlPresetRepository(database, outbox, ids, clock, dispatchers).observeAll().first()
            assertEquals(false, again.any { it.id == tabata.id })
        }
}
