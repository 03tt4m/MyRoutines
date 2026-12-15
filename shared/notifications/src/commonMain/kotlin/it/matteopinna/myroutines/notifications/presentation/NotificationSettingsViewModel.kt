package it.matteopinna.myroutines.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.designsystem.component.MessageQueue
import it.matteopinna.myroutines.designsystem.component.UserMessage
import it.matteopinna.myroutines.notifications.data.OverdueNotificationMode
import it.matteopinna.myroutines.notifications.data.ReminderPreferences
import it.matteopinna.myroutines.notifications.data.ReminderSettings
import it.matteopinna.myroutines.notifications.domain.AutoGroup
import it.matteopinna.myroutines.notifications.domain.AutoReminderSource
import it.matteopinna.myroutines.notifications.domain.QuietHoursRepository
import it.matteopinna.myroutines.notifications.domain.QuietPeriod
import it.matteopinna.myroutines.notifications.resources.Res
import it.matteopinna.myroutines.notifications.resources.error_days
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationSettingsViewModel(
    private val settings: ReminderSettings,
    private val quietHours: QuietHoursRepository,
    autoSources: List<AutoReminderSource>,
) : ViewModel() {
    private val queue = MessageQueue()
    val messages = queue.messages

    val preferences: StateFlow<ReminderPreferences> =
        settings.observe().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ReminderPreferences(),
        )

    val periods: StateFlow<List<QuietPeriod>> =
        quietHours.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** The task categories and calendars automatic reminders can be set for. */
    val autoGroups: StateFlow<List<AutoGroup>> =
        combine(autoSources.map { it.observeGroups() }) { lists -> lists.toList().flatten() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val autoRules: StateFlow<Map<String, List<Int>>> =
        settings.observeAuto().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    /** Switches one offset on or off for a group. */
    fun toggleAuto(group: String, offset: Int) {
        val now = autoRules.value[group].orEmpty()
        val next = if (offset in now) now - offset else now + offset
        viewModelScope.launch { settings.setAuto(group, next.sorted()) }
    }

    fun setEnabled(enabled: Boolean) = viewModelScope.launch { settings.setEnabled(enabled) }

    fun setDefaultMinute(minute: Int) = viewModelScope.launch { settings.setDefaultMinute(minute) }

    fun setSnoozeMinutes(minutes: Int) = viewModelScope.launch { settings.setSnoozeMinutes(minutes) }

    fun setEventDefault(minutes: Int?) = viewModelScope.launch { settings.setEventDefault(minutes) }

    fun setOverdueMinute(minute: Int?) = viewModelScope.launch { settings.setOverdueMinute(minute) }

    fun setOverdueMode(mode: OverdueNotificationMode) = viewModelScope.launch { settings.setOverdueMode(mode) }

    fun save(period: QuietPeriod, onSaved: () -> Unit) =
        viewModelScope.launch {
            when (val outcome = quietHours.save(period)) {
                is Outcome.Success -> {
                    onSaved()
                }

                is Outcome.Failure -> {
                    if ((outcome.error as? AppError.Validation)?.field == "days") {
                        queue.send(UserMessage(Res.string.error_days))
                    } else {
                        queue.reportFailure(outcome)
                    }
                }
            }
        }

    fun delete(period: QuietPeriod) = viewModelScope.launch { queue.reportFailure(quietHours.delete(period.id)) }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
