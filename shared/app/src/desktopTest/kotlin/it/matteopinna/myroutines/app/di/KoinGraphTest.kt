package it.matteopinna.myroutines.app.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.app.privacy.ResetViewModel
import it.matteopinna.myroutines.app.settings.AppViewModel
import it.matteopinna.myroutines.app.settings.backup.BackupViewModel
import it.matteopinna.myroutines.app.settings.backup.LedgerExchangeViewModel
import it.matteopinna.myroutines.app.settings.diagnostics.DiagnosticsViewModel
import it.matteopinna.myroutines.app.shell.InboxConversionViewModel
import it.matteopinna.myroutines.core.logging.DiagnosticLog
import it.matteopinna.myroutines.core.logging.Logger
import it.matteopinna.myroutines.core.rule.RuleContextProvider
import it.matteopinna.myroutines.database.di.desktopDatabaseModule
import it.matteopinna.myroutines.designsystem.settings.SettingsPage
import it.matteopinna.myroutines.designsystem.settings.SettingsSection
import it.matteopinna.myroutines.feature.analytics.presentation.StatisticsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.CalendarViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.TodayEventsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.planner.PlannerViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.review.DayReviewViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.review.WeekPlanViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.settings.ConflictConfirmationSettingsViewModel
import it.matteopinna.myroutines.feature.calendar.presentation.settings.PlannerSettingsViewModel
import it.matteopinna.myroutines.feature.goals.presentation.GoalsViewModel
import it.matteopinna.myroutines.feature.projects.presentation.ProjectsViewModel
import it.matteopinna.myroutines.feature.routines.presentation.RoutinesViewModel
import it.matteopinna.myroutines.feature.search.presentation.SearchViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.capture.QuickCaptureViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.checklists.StandaloneChecklistViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.inbox.InboxViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.labels.LabelsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.places.PlaceViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.OverdueSettingsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.settings.ParentCompletionSettingsViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.tasks.TasksViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.templates.DuplicateViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.templates.TemplatesViewModel
import it.matteopinna.myroutines.feature.tasks.presentation.today.TodayViewModel
import it.matteopinna.myroutines.feature.timer.platform.AmbientSupervisor
import it.matteopinna.myroutines.feature.timer.platform.TimerSupervisor
import it.matteopinna.myroutines.feature.timer.platform.desktopTimerModule
import it.matteopinna.myroutines.feature.timer.presentation.ActivityLogViewModel
import it.matteopinna.myroutines.feature.timer.presentation.TimerViewModel
import it.matteopinna.myroutines.notifications.engine.ReminderSupervisor
import it.matteopinna.myroutines.notifications.platform.desktopNotificationsModule
import it.matteopinna.myroutines.notifications.presentation.NotificationCenterViewModel
import it.matteopinna.myroutines.notifications.presentation.NotificationSettingsViewModel
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.di.desktopSyncModule
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.presentation.CalendarAccountViewModel
import it.matteopinna.myroutines.sync.presentation.GoogleCopyViewModel
import it.matteopinna.myroutines.sync.presentation.SyncViewModel
import it.matteopinna.myroutines.sync.presentation.TasksAccountViewModel
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.nio.file.Files
import kotlin.reflect.KClass
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Builds the production dependency graph of the Windows app on a temporary folder and resolves every screen's
 * ViewModel and the background services. Koin checks bindings only when something asks for them, so a missing
 * or moved binding would otherwise surface as a crash when the user opens that screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class KoinGraphTest {
    private val dataDirectory = Files.createTempDirectory("myroutines-koin").toFile()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun everyScreenAndServiceResolves() {
        val koin =
            startKoin {
                modules(
                    sharedModules + desktopDatabaseModule(dataDirectory) + desktopTimerModule(dataDirectory) +
                        desktopNotificationsModule() + desktopSyncModule(dataDirectory),
                )
            }.koin
        val failures = mutableListOf<String>()
        for (type in REQUIRED) {
            runCatching { koin.get<Any>(type) }
                .onSuccess { instance -> (instance as? ViewModel)?.viewModelScope?.cancel() }
                .onFailure { error ->
                    val chain =
                        generateSequence(
                            error,
                        ) { it.cause }.joinToString(" <- ") { "${it::class.simpleName} ${it.message}" }
                    failures += "${type.simpleName}: $chain"
                }
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n"))
        assertEquals(
            MODULE_PAGES,
            koin.getAll<SettingsPage>().map { it.section to it.position }.sortedWith(
                compareBy({ it.first }, { it.second }),
            ),
        )
    }

    private companion object {
        /** The settings pages the modules register: a missing one would silently disappear from the hub. */
        val MODULE_PAGES =
            listOf(
                SettingsSection.CALENDAR to 0,
                SettingsSection.CALENDAR to 1,
                SettingsSection.CALENDAR to 2,
                SettingsSection.CALENDAR to 3,
                SettingsSection.GOOGLE_TASKS to 0,
                SettingsSection.TASKS to 0,
                SettingsSection.PLANNER to 0,
                SettingsSection.REMINDERS to 0,
                SettingsSection.REMINDERS to 1,
                SettingsSection.LABELS to 0,
                SettingsSection.TEMPLATES to 0,
            )

        val REQUIRED: List<KClass<*>> =
            listOf(
                Logger::class,
                DiagnosticLog::class,
                RuleContextProvider::class,
                TimerSupervisor::class,
                AmbientSupervisor::class,
                ReminderSupervisor::class,
                SyncCoordinator::class,
                CalendarCoordinator::class,
                AppViewModel::class,
                BackupViewModel::class,
                LedgerExchangeViewModel::class,
                DiagnosticsViewModel::class,
                InboxConversionViewModel::class,
                TodayViewModel::class,
                InboxViewModel::class,
                QuickCaptureViewModel::class,
                TasksViewModel::class,
                ProjectsViewModel::class,
                LabelsViewModel::class,
                TemplatesViewModel::class,
                DuplicateViewModel::class,
                PlaceViewModel::class,
                StandaloneChecklistViewModel::class,
                OverdueSettingsViewModel::class,
                ParentCompletionSettingsViewModel::class,
                CalendarViewModel::class,
                TodayEventsViewModel::class,
                PlannerViewModel::class,
                DayReviewViewModel::class,
                WeekPlanViewModel::class,
                ConflictConfirmationSettingsViewModel::class,
                PlannerSettingsViewModel::class,
                GoalsViewModel::class,
                RoutinesViewModel::class,
                TimerViewModel::class,
                ActivityLogViewModel::class,
                StatisticsViewModel::class,
                SearchViewModel::class,
                NotificationCenterViewModel::class,
                NotificationSettingsViewModel::class,
                SyncViewModel::class,
                CalendarAccountViewModel::class,
                GoogleCopyViewModel::class,
                TasksCoordinator::class,
                TasksAccountViewModel::class,
                ResetViewModel::class,
            )
    }
}
