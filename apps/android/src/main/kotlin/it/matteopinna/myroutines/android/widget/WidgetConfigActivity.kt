package it.matteopinna.myroutines.android.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import it.matteopinna.myroutines.android.MainActivity
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.Choice
import it.matteopinna.myroutines.android.quick.ChoiceList
import it.matteopinna.myroutines.android.quick.QuickActions
import it.matteopinna.myroutines.android.tile.FocusTileService
import it.matteopinna.myroutines.designsystem.theme.MyRoutinesTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.tasks.domain.AgendaFilter
import org.koin.mp.KoinPlatform

/**
 * Options of one widget (when it is added or held down) or of the Focus tile (held down). The system
 * starts it, so it is exported; it only changes what our own widgets show, and only for ids of ours.
 */
class WidgetConfigActivity : ComponentActivity() {
    private val options: WidgetOptions get() = KoinPlatform.getKoin().get()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        if (intent.action == TileService.ACTION_QS_TILE_PREFERENCES) {
            configureTile()
        } else {
            configureWidget()
        }
    }

    private fun configureTile() {
        val tile = intent.getParcelableExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName::class.java)
        if (tile?.className != FocusTileService::class.java.name) {
            // The other tiles have nothing to choose: holding them down opens the app.
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        show { PresetOptions(options.tilePreset()) { options.setTilePreset(it) } }
    }

    private fun configureWidget() {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider
        if (provider == null || provider.packageName != packageName) return finish()
        when (provider.className) {
            TodayWidgetProvider::class.java.name -> {
                show(id) { TodayOptions(id) }
            }

            CalendarWidgetProvider::class.java.name -> {
                show(id) { CalendarOptions(id) }
            }

            RoutinesWidgetProvider::class.java.name -> {
                show(id) { RoutineOptions(id) }
            }

            TimerWidgetProvider::class.java.name -> {
                show(id) { PresetOptions(options.timerPreset(id)) { options.setTimerPreset(id, it) } }
            }

            else -> {
                finish()
            }
        }
    }

    private fun show(widgetId: Int? = null, content: @Composable Saver.() -> Unit) {
        val saver =
            Saver {
                if (widgetId != null) {
                    setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                }
                KoinPlatform.getKoin().get<WidgetRefresher>().refreshOnce {}
                finish()
            }
        setContent { MyRoutinesTheme(style = PlatformStyle.MOBILE) { saver.content() } }
    }

    /** Closes the dialog after a choice was stored, telling the launcher the widget is ready. */
    private class Saver(
        val done: () -> Unit,
    )

    @Composable
    private fun Saver.TodayOptions(id: Int) {
        val choices =
            listOf(
                Choice(AgendaFilter.ALL, stringResource(R.string.config_filter_all)),
                Choice(AgendaFilter.OVERDUE_ONLY, stringResource(R.string.config_filter_overdue)),
                Choice(AgendaFilter.WITHOUT_OVERDUE, stringResource(R.string.config_filter_without_overdue)),
            )
        OptionsDialog(R.string.config_today_title, choices, options.agendaFilter(id)) {
            options.setAgendaFilter(id, it)
        }
    }

    @Composable
    private fun Saver.CalendarOptions(id: Int) {
        val today = stringResource(R.string.config_days_today)
        val choices =
            CALENDAR_DAY_CHOICES.map { days ->
                Choice(days, if (days == 1) today else stringResource(R.string.config_days, days))
            }
        OptionsDialog(R.string.config_calendar_title, choices, options.calendarDays(id)) {
            options.setCalendarDays(id, it)
        }
    }

    @Composable
    private fun Saver.RoutineOptions(id: Int) {
        val choices =
            listOf(
                Choice(false, stringResource(R.string.config_routines_todo)),
                Choice(true, stringResource(R.string.config_routines_all)),
            )
        OptionsDialog(R.string.config_routines_title, choices, options.showDoneRoutines(id)) {
            options.setShowDoneRoutines(id, it)
        }
    }

    @Composable
    private fun Saver.PresetOptions(current: String?, save: (String?) -> Unit) {
        val actions = remember { KoinPlatform.getKoin().get<QuickActions>() }
        val presets by remember { actions.observePresets(limit = Int.MAX_VALUE) }.collectAsState(emptyList())
        val last: Choice<String?> = Choice(null, stringResource(R.string.config_preset_last))
        val choices = listOf(last) + presets.map { Choice<String?>(it.id, it.name) }
        OptionsDialog(R.string.config_preset_title, choices, current, save)
    }

    @Composable
    private fun <T> Saver.OptionsDialog(title: Int, choices: List<Choice<T>>, current: T, save: (T) -> Unit) {
        var selected by remember { mutableStateOf(current) }
        AlertDialog(
            onDismissRequest = ::finish,
            title = { Text(stringResource(title)) },
            text = { ChoiceList(choices, selected, onSelected = { selected = it }) },
            confirmButton = {
                TextButton(onClick = {
                    save(selected)
                    done()
                }) { Text(stringResource(R.string.capture_save)) }
            },
            dismissButton = { TextButton(onClick = ::finish) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
