package it.matteopinna.myroutines.android.shortcut

import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.QuickActions
import it.matteopinna.myroutines.android.quick.QuickStartActivity
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Dynamic shortcuts: one "Focus <preset>" per preset, the one used last first. They follow the presets
 * the user edits, adds or deletes. The fixed ones (capture, stopwatch) are in `res/xml/shortcuts.xml`.
 */
class FocusShortcuts(
    private val context: Context,
    private val actions: QuickActions,
) {
    private val manager = context.getSystemService(ShortcutManager::class.java)

    fun follow(scope: CoroutineScope): Job =
        scope.launch {
            actions.observePresets(limit = slots()).distinctUntilChanged().collect(::publish)
        }

    /** Launchers show about four shortcuts: what the static ones leave free is for presets. */
    private fun slots(): Int =
        (manager.maxShortcutCountPerActivity - manager.manifestShortcuts.size).coerceIn(
            0,
            MAX_PRESETS,
        )

    private fun publish(presets: List<TimerPreset>) {
        val icon = Icon.createWithResource(context, R.drawable.ic_shortcut_focus)
        manager.dynamicShortcuts =
            presets.mapIndexed { rank, preset ->
                ShortcutInfo
                    .Builder(context, "focus-${preset.id}")
                    .setShortLabel(context.getString(R.string.shortcut_focus_short, preset.name))
                    .setLongLabel(context.getString(R.string.shortcut_focus_long, preset.name))
                    .setIcon(icon)
                    .setIntent(QuickStartActivity.focusIntent(context, preset.id))
                    .setRank(rank)
                    .build()
            }
    }

    private companion object {
        const val MAX_PRESETS = 3
    }
}
