package it.matteopinna.myroutines.app.settings

import it.matteopinna.myroutines.app.features.FeatureFlags
import it.matteopinna.myroutines.core.calendar.ProjectLabels
import it.matteopinna.myroutines.core.lock.AppLockRepository
import it.matteopinna.myroutines.core.storage.SettingDefinition
import it.matteopinna.myroutines.core.storage.SettingScope
import it.matteopinna.myroutines.feature.analytics.data.StoreStatisticsLayout
import it.matteopinna.myroutines.feature.calendar.data.ApprovedOverlaps
import it.matteopinna.myroutines.feature.calendar.data.ConflictConfirmationSettings
import it.matteopinna.myroutines.feature.calendar.data.GoogleAttendance
import it.matteopinna.myroutines.feature.goals.data.StoreGoalDashboard
import it.matteopinna.myroutines.feature.tasks.data.ParentCompletionSettings
import it.matteopinna.myroutines.feature.tasks.data.SavedViewStore
import it.matteopinna.myroutines.feature.timer.domain.AmbientSettings
import it.matteopinna.myroutines.feature.timer.domain.TimerVolume
import it.matteopinna.myroutines.sync.calendar.CopySettings
import it.matteopinna.myroutines.sync.presentation.SyncKeys
import it.matteopinna.myroutines.sync.tasks.TasksSettings

/**
 * The keys of the settings store the app names one by one, with their scope. Together with [sharedPrefixes]
 * they say what follows the account to the other devices (ADR 0053): every preference does, while what belongs
 * to the machine (lock, Windows behaviour, sounds, language) or only records its state stays here.
 */
internal object SettingKeys {
    val themeMode = SettingDefinition("appearance.theme_mode", SettingScope.SHARED)
    val amoled = SettingDefinition("appearance.amoled", SettingScope.SHARED)
    val accent = SettingDefinition("appearance.accent", SettingScope.SHARED)
    val density = SettingDefinition("appearance.density", SettingScope.SHARED)
    val reducedMotion = SettingDefinition("appearance.reduced_motion", SettingScope.SHARED)
    val textSize = SettingDefinition("appearance.text_size", SettingScope.SHARED)

    // "Programmato" theme: minutes from midnight when it is light.
    val lightFrom = SettingDefinition("appearance.light_from", SettingScope.SHARED)
    val lightTo = SettingDefinition("appearance.light_to", SettingScope.SHARED)

    // B3 part 1: learned task duration estimates.
    val plannerDurationLearning = SettingDefinition("planner.duration_learning_enabled", SettingScope.SHARED)

    // B3 part 1: "proponi ogni mattina" planner proposal; the date of the last one stays on the device.
    val plannerProposeEveryMorning = SettingDefinition("planner.propose_every_morning", SettingScope.SHARED)
    val plannerAutomation = SettingDefinition("planner.automation", SettingScope.SHARED)
    val plannerLastProposeDate = SettingDefinition("planner.last_propose_date", SettingScope.DEVICE)

    val menuLayout = SettingDefinition("home.menu_layout", SettingScope.SHARED)
    val startPage = SettingDefinition("home.start_page", SettingScope.SHARED)
    val todayView = SettingDefinition("home.today_view", SettingScope.SHARED)
    val todayOrder = SettingDefinition("home.today_order", SettingScope.SHARED)
    val todayHidden = SettingDefinition("home.today_hidden", SettingScope.SHARED)

    val windowsShortcuts = SettingDefinition("windows.shortcuts", SettingScope.DEVICE)
    val windowsStartup = SettingDefinition("windows.startup", SettingScope.DEVICE)
    val windowsClose = SettingDefinition("windows.close_behavior", SettingScope.DEVICE)
    val windowsMiniWindow = SettingDefinition("windows.mini_window", SettingScope.DEVICE)
    val windowsTrayItems = SettingDefinition("windows.tray_items", SettingScope.DEVICE)

    // Android only, per device: background jobs wait for Wi-Fi (ADR 0007/0008).
    val syncWifiOnly = SettingDefinition(SyncKeys.WIFI_ONLY, SettingScope.DEVICE)

    // The language of this PC; Android keeps its own per-app choice.
    val language = SettingDefinition("appearance.language", SettingScope.DEVICE)

    // App lock with the device protection (ADR 0030): each device chooses for itself.
    val lockEnabled = SettingDefinition(AppLockRepository.ENABLED_KEY, SettingScope.DEVICE)
    val lockDelay = SettingDefinition(AppLockRepository.DELAY_KEY, SettingScope.DEVICE)

    val timerVolume = SettingDefinition(TimerVolume.KEY, SettingScope.DEVICE)
    val ambientSound = SettingDefinition(AmbientSettings.SOUND_KEY, SettingScope.DEVICE)
    val ambientVolume = SettingDefinition(AmbientSettings.VOLUME_KEY, SettingScope.DEVICE)

    // Written by feature modules; listed here so the sync knows they are shared.
    val overduePolicy = SettingDefinition("tasks.overdue_policy", SettingScope.SHARED)
    val parentCompletion = SettingDefinition("tasks.parent_completion", SettingScope.SHARED)
    val insightsEnabled = SettingDefinition("analytics.insights.enabled", SettingScope.SHARED)
    val insightsMuted = SettingDefinition("analytics.insights.muted", SettingScope.SHARED)
    val insightsDismissed = SettingDefinition("analytics.insights.dismissed", SettingScope.SHARED)
    val goalDashboardOrder = SettingDefinition(StoreGoalDashboard.ORDER, SettingScope.SHARED)
    val goalDashboardHidden = SettingDefinition(StoreGoalDashboard.HIDDEN, SettingScope.SHARED)
    val statisticsOrder = SettingDefinition(StoreStatisticsLayout.ORDER, SettingScope.SHARED)
    val statisticsHidden = SettingDefinition(StoreStatisticsLayout.HIDDEN, SettingScope.SHARED)
    val featuresOff = SettingDefinition(FeatureFlags.OFF, SettingScope.SHARED)
    val gamification = SettingDefinition(StoreStatisticsLayout.GAMIFICATION, SettingScope.SHARED)
    val categoryParentCompletion = SettingDefinition(ParentCompletionSettings.CATEGORIES_KEY, SettingScope.SHARED)
    val dismissedSuggestions = SettingDefinition("suggestions.dismissed", SettingScope.SHARED)
    val projectParentCompletion = SettingDefinition(ParentCompletionSettings.PROJECTS_KEY, SettingScope.SHARED)
    val statisticsOverlap = SettingDefinition(StoreStatisticsLayout.COUNT_ONCE, SettingScope.SHARED)
    val taskSavedViews = SettingDefinition(SavedViewStore.KEY, SettingScope.SHARED)
    val calendarConflictConfirmation = SettingDefinition(ConflictConfirmationSettings.KEY, SettingScope.SHARED)
    val approvedOverlaps = SettingDefinition(ApprovedOverlaps.KEY, SettingScope.SHARED)
    val googleAttendance = SettingDefinition(GoogleAttendance.KEY, SettingScope.SHARED)
    val projectLabels = SettingDefinition(ProjectLabels.KEY, SettingScope.SHARED)

    /** Copy of internal events to Google Calendar (ADR 0008): one choice for every device of the account. */
    val googleCopy = CopySettings.keys.map { SettingDefinition(it, SettingScope.SHARED) }

    /** Google Tasks (ADR 0016): one device talks to Google, chosen for the whole account. */
    val googleTasks = TasksSettings.sharedKeys.map { SettingDefinition(it, SettingScope.SHARED) }

    val all =
        listOf(
            themeMode,
            amoled,
            accent,
            density,
            reducedMotion,
            textSize,
            lightFrom,
            lightTo,
            plannerDurationLearning,
            plannerProposeEveryMorning,
            plannerAutomation,
            plannerLastProposeDate,
            menuLayout,
            startPage,
            todayView,
            todayOrder,
            todayHidden,
            windowsShortcuts,
            windowsStartup,
            windowsClose,
            windowsMiniWindow,
            windowsTrayItems,
            syncWifiOnly,
            language,
            lockEnabled,
            lockDelay,
            timerVolume,
            ambientSound,
            ambientVolume,
            overduePolicy,
            parentCompletion,
            categoryParentCompletion,
            dismissedSuggestions,
            insightsEnabled,
            insightsMuted,
            insightsDismissed,
            goalDashboardOrder,
            goalDashboardHidden,
            statisticsOrder,
            statisticsHidden,
            statisticsOverlap,
            featuresOff,
            gamification,
            projectParentCompletion,
            taskSavedViews,
            calendarConflictConfirmation,
            approvedOverlaps,
            googleAttendance,
            projectLabels,
        ) + googleCopy + googleTasks
    val shared = all.filter { it.scope == SettingScope.SHARED }

    /** Families of keys written by the features, many of them one per day or per colour. */
    val sharedPrefixes =
        setOf(
            "analytics.",
            "appearance.",
            "calendar.",
            "features.",
            "goals.",
            "google_calendar.",
            "home.",
            "planner.",
            "reminders.",
            "suggestions.",
            "tasks.",
            "timer.show_summary",
        )

    /** Under a shared prefix, but about this device: its screen, its notifications, what it already did. */
    val deviceOnly =
        setOf(
            language.key,
            plannerLastProposeDate.key,
            "calendar.view",
            "calendar.hidden",
            "calendar.hidden_google_events",
            "google_calendar.account",
            "reminders.enabled",
            "reminders.last_check",
            "planner.leave_reminder",
            "tasks.list.layout",
        )
}
