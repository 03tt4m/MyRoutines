package it.matteopinna.myroutines.app.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.database.backup.AutomaticBackups
import it.matteopinna.myroutines.database.trash.Trash
import it.matteopinna.myroutines.designsystem.theme.Accent
import it.matteopinna.myroutines.designsystem.theme.Density
import it.matteopinna.myroutines.designsystem.theme.TextSize
import it.matteopinna.myroutines.designsystem.theme.ThemeMode
import it.matteopinna.myroutines.feature.tasks.data.TaskMaintenance
import it.matteopinna.myroutines.sync.drive.DriveBackups
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.awaitCloudChecked
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Both setting groups, read together so the shell can wait for them before choosing the first page. */
data class AppSettings(
    val appearance: AppearanceSettings,
    val home: HomeSettings,
)

/** What the settings page can change. */
interface SettingsActions {
    fun onThemeModeSelected(mode: ThemeMode)

    fun onAmoledChanged(enabled: Boolean)

    fun onDensitySelected(density: Density)

    fun onReducedMotionChanged(enabled: Boolean)

    fun onAccentSelected(accent: Accent)

    fun onTextSizeSelected(size: TextSize)

    fun onLightFromSelected(minutes: Int)

    fun onLightToSelected(minutes: Int)

    fun onAppearanceReset()

    fun onStartPageSelected(page: StartPage)

    fun onTodayViewSelected(view: TodayView)

    fun onTodayLayoutChanged(layout: TodayLayout)

    fun onHomeReset()
}

class AppViewModel(
    private val appearanceRepository: AppearanceSettingsRepository,
    private val homeRepository: HomeSettingsRepository,
    private val automaticBackups: AutomaticBackups,
    private val taskMaintenance: TaskMaintenance,
    private val trash: Trash,
    private val driveBackups: DriveBackups,
    private val sync: SyncCoordinator,
) : ViewModel(),
    SettingsActions {
    init {
        // Daily copy of the data, taken in the background at app start; then the copy on Google Drive if enabled.
        viewModelScope.launch {
            automaticBackups.runIfDue()
            driveBackups.uploadIfDue()
        }
        // New occurrences of repeating tasks and late deadlines, now and after each midnight.
        viewModelScope.launch { taskMaintenance.runDaily() }
        // What has been in the Trash longer than the retention is deleted for good (ADR 0014), once the cloud
        // has been read: another device may have restored it meanwhile.
        viewModelScope.launch {
            sync.awaitCloudChecked()
            trash.purgeExpired()
        }
    }

    /** Null until the stored values are read: the start page depends on them. */
    val settings: StateFlow<AppSettings?> =
        combine(appearanceRepository.observe(), homeRepository.observe(), ::AppSettings)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    override fun onThemeModeSelected(mode: ThemeMode) = launch { appearanceRepository.setThemeMode(mode) }

    override fun onAmoledChanged(enabled: Boolean) = launch { appearanceRepository.setAmoled(enabled) }

    override fun onDensitySelected(density: Density) = launch { appearanceRepository.setDensity(density) }

    override fun onReducedMotionChanged(enabled: Boolean) = launch { appearanceRepository.setReducedMotion(enabled) }

    override fun onAccentSelected(accent: Accent) = launch { appearanceRepository.setAccent(accent) }

    override fun onTextSizeSelected(size: TextSize) = launch { appearanceRepository.setTextSize(size) }

    override fun onLightFromSelected(minutes: Int) = launch { appearanceRepository.setLightFrom(minutes) }

    override fun onLightToSelected(minutes: Int) = launch { appearanceRepository.setLightTo(minutes) }

    override fun onAppearanceReset() = launch { appearanceRepository.reset() }

    override fun onStartPageSelected(page: StartPage) = launch { homeRepository.setStartPage(page) }

    override fun onTodayViewSelected(view: TodayView) = launch { homeRepository.setTodayView(view) }

    override fun onTodayLayoutChanged(layout: TodayLayout) = launch { homeRepository.setTodayLayout(layout) }

    override fun onHomeReset() = launch { homeRepository.reset() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
