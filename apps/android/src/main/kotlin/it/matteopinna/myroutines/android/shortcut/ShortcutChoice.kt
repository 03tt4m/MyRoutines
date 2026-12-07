package it.matteopinna.myroutines.android.shortcut

import android.content.Context
import android.content.Intent
import android.net.Uri
import it.matteopinna.myroutines.android.MainActivity
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.CaptureActivity
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.android.quick.QuickStartActivity
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset

private val COUNTDOWN_MINUTES = listOf(5, 10, 15, 25, 45, 60)

/** One action a shortcut can do; [label] is also the name proposed for it. */
internal data class ShortcutChoice(
    val key: String,
    val label: String,
    val icon: Int,
    val intent: Intent,
)

/** Everything the user can put on the home screen as a shortcut of their own (ADR 0028). */
internal fun shortcutChoices(context: Context, presets: List<TimerPreset>): List<ShortcutChoice> {
    val presetChoices =
        presets.map { preset ->
            ShortcutChoice(
                key = "preset-${preset.id}",
                label = context.getString(R.string.shortcut_focus_short, preset.name),
                icon = R.drawable.ic_shortcut_focus,
                intent = QuickStartActivity.focusIntent(context, preset.id),
            )
        }
    val countdowns =
        COUNTDOWN_MINUTES.map { minutes ->
            ShortcutChoice(
                key = "countdown-$minutes",
                label = context.getString(R.string.shortcut_countdown, minutes),
                icon = R.drawable.ic_shortcut_timer,
                intent = QuickStartActivity.countdownIntent(context, minutes),
            )
        }
    val others =
        listOf(
            stopwatchChoice(context),
            captureChoice(context),
            sectionChoice(context, QuickIntents.SECTION_TASKS, R.string.shortcut_open_tasks),
            sectionChoice(context, QuickIntents.SECTION_ROUTINES, R.string.shortcut_open_routines),
            sectionChoice(context, QuickIntents.SECTION_CALENDAR, R.string.shortcut_open_calendar),
        )
    return presetChoices + countdowns + others
}

private fun stopwatchChoice(context: Context) =
    ShortcutChoice(
        key = "stopwatch",
        label = context.getString(R.string.shortcut_timer_short),
        icon = R.drawable.ic_shortcut_timer,
        intent =
            Intent(context, QuickStartActivity::class.java).setAction(QuickStartActivity.ACTION_TOGGLE_TIMER),
    )

private fun captureChoice(context: Context) =
    ShortcutChoice(
        key = "capture",
        label = context.getString(R.string.shortcut_capture_short),
        icon = R.drawable.ic_shortcut_capture,
        intent = Intent(context, CaptureActivity::class.java).setAction(CaptureActivity.ACTION_SHORTCUT_CAPTURE),
    )

private fun sectionChoice(context: Context, section: String, label: Int) =
    ShortcutChoice(
        key = "section-$section",
        label = context.getString(label),
        icon = R.drawable.ic_shortcut_capture,
        intent =
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(Uri.parse("myroutines://section/$section"))
                .putExtra(QuickIntents.EXTRA_OPEN_SECTION, section),
    )
