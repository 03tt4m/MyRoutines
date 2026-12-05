package it.matteopinna.myroutines.android.tile

import android.service.quicksettings.Tile
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.engine.SyncProblem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.mp.KoinPlatform

/** One tap asks for a sync pass; the subtitle says how the last one ended. Disabled without an account. */
class SyncTileService : QuickTileService() {
    override val iconRes = R.drawable.ic_sync

    private val coordinator: SyncCoordinator get() = KoinPlatform.getKoin().get()

    override fun model(): Flow<TileModel> =
        coordinator.status.map { status ->
            val label = getString(R.string.tile_sync_label)
            when {
                !status.configured || status.account == null -> {
                    TileModel(Tile.STATE_UNAVAILABLE, label, getString(R.string.tile_sync_not_linked))
                }

                status.running -> {
                    TileModel(Tile.STATE_ACTIVE, label, getString(R.string.tile_sync_running))
                }

                status.problem == SyncProblem.OFFLINE -> {
                    TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_sync_offline))
                }

                status.problem == SyncProblem.QUOTA -> {
                    TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_sync_quota))
                }

                status.problem == SyncProblem.SIGNED_OUT -> {
                    TileModel(Tile.STATE_UNAVAILABLE, label, getString(R.string.tile_sync_signed_out))
                }

                status.problem == SyncProblem.SERVER -> {
                    TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_sync_server))
                }

                status.problem == SyncProblem.LOCAL -> {
                    TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_sync_local))
                }

                status.lastSuccessAt != null -> {
                    TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_sync_done))
                }

                else -> {
                    TileModel(Tile.STATE_INACTIVE, label, getString(R.string.tile_sync_idle))
                }
            }
        }

    override fun onClick() {
        val status = coordinator.status.value
        if (status.configured && status.account != null && !status.running) coordinator.request(manual = true)
    }
}

/** Opens the Tasks section: the same navigation a tap on a task notification uses. */
class TasksTileService : QuickTileService() {
    override val iconRes = R.drawable.ic_tasks

    override fun model(): Flow<TileModel> =
        flowOf(
            TileModel(
                Tile.STATE_INACTIVE,
                getString(R.string.tile_tasks_label),
                getString(R.string.tile_tasks_subtitle),
            ),
        )

    override fun onClick() = startActivityAndCollapse(QuickIntents.openTasks(this))
}
