package it.matteopinna.myroutines.android.tile

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.QuickActions
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.android.widget.WidgetOptions
import it.matteopinna.myroutines.feature.tasks.domain.InboxSource
import it.matteopinna.myroutines.feature.timer.domain.TimerKind
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import it.matteopinna.myroutines.feature.timer.domain.TimerSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** What a tile shows. The system keeps the tile; the service only fills it while it is visible. */
internal data class TileModel(
    val state: Int,
    val label: String,
    val subtitle: String?,
)

/** Follows the data only while the Quick Settings panel is open, so a closed panel costs nothing. */
abstract class QuickTileService : TileService() {
    private var scope: CoroutineScope? = null

    protected val actions: QuickActions get() = KoinPlatform.getKoin().get()

    internal abstract fun model(): Flow<TileModel>

    protected abstract val iconRes: Int

    override fun onStartListening() {
        val listening = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = listening
        listening.launch { model().collect(::render) }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
    }

    private fun render(model: TileModel) {
        val tile = qsTile ?: return
        tile.state = model.state
        tile.label = model.label
        tile.subtitle = model.subtitle
        tile.icon = Icon.createWithResource(this, iconRes)
        tile.updateTile()
    }
}

class TimerTileService : QuickTileService() {
    override val iconRes = R.drawable.ic_timer

    override fun model(): Flow<TileModel> =
        actions.observeActiveTimer().map { session ->
            val subtitle =
                when {
                    session == null -> R.string.tile_timer_start
                    session.isPaused -> R.string.tile_timer_paused
                    else -> R.string.tile_timer_running
                }
            TileModel(
                state = if (session != null && !session.isPaused) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE,
                label = getString(R.string.tile_timer_label),
                subtitle = getString(subtitle),
            )
        }

    override fun onClick() = actions.launch { toggleTimer() }
}

class FocusTileService : QuickTileService() {
    override val iconRes = R.drawable.ic_focus

    private val options: WidgetOptions get() = KoinPlatform.getKoin().get()

    override fun model(): Flow<TileModel> =
        combine(actions.observeActiveTimer(), actions.observePresets(limit = Int.MAX_VALUE)) { session, presets ->
            // The preset chosen for the tile, or the one used last.
            val chosen = options.tilePreset()
            focusModel(session, presets.firstOrNull { it.id == chosen } ?: presets.firstOrNull())
        }

    private fun focusModel(session: TimerSession?, next: TimerPreset?): TileModel {
        val label = getString(R.string.tile_focus_label)
        return when {
            session == null -> {
                TileModel(Tile.STATE_INACTIVE, label, next?.name)
            }

            session.kind == TimerKind.POMODORO_WORK || session.kind.isPlan -> {
                TileModel(
                    Tile.STATE_ACTIVE,
                    label,
                    getString(R.string.tile_focus_active),
                )
            }

            session.kind.isBreak -> {
                TileModel(Tile.STATE_ACTIVE, label, getString(R.string.tile_focus_break))
            }

            else -> {
                TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_focus_busy))
            }
        }
    }

    /** A running Pomodoro (work or break) or interval timer is stopped; otherwise one starts with the last preset. */
    override fun onClick() =
        actions.launch {
            val active = observeActiveTimer().firstOrNull()
            if (active != null && active.isFocusSession()) {
                finishTimer()
            } else {
                startFocus(options.tilePreset())
            }
        }
}

/** A Pomodoro (work or break) or an interval timer: what the Focus tile starts and stops. */
private fun TimerSession.isFocusSession(): Boolean =
    kind == TimerKind.POMODORO_WORK || kind.isBreak || kind.isPlan

class CaptureTileService : QuickTileService() {
    override val iconRes = R.drawable.ic_edit

    override fun model(): Flow<TileModel> =
        flowOf(
            TileModel(
                Tile.STATE_INACTIVE,
                getString(R.string.tile_capture_label),
                getString(R.string.tile_capture_subtitle),
            ),
        )

    override fun onClick() = startActivityAndCollapse(QuickIntents.capture(this, InboxSource.ANDROID_QUICK_SETTINGS))
}
