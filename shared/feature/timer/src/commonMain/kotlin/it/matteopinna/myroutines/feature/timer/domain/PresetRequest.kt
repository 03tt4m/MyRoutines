package it.matteopinna.myroutines.feature.timer.domain

/**
 * The request that starts this preset: the first work session of a Pomodoro series, or the whole plan
 * of an interval or progressive preset. One place for every start (the screen, shortcuts, tiles).
 */
fun TimerPreset.startRequest(title: String, taskId: String?, seriesId: String, cycle: Int = 1): TimerRequest {
    val plan = plan
    return if (plan != null) {
        TimerRequest(
            kind = if (plan.isProgressive) TimerKind.PROGRESSIVE else TimerKind.INTERVALS,
            title = title,
            taskId = taskId,
            target = plan.total,
            presetId = id,
            autoEnd = true,
            plan = plan,
            sound = sound,
        )
    } else {
        TimerRequest(
            kind = TimerKind.POMODORO_WORK,
            title = title,
            taskId = taskId,
            target = settings.work,
            seriesId = seriesId,
            cycle = cycle,
            presetId = id,
            autoEnd = autoStartBreak,
            sound = sound,
        )
    }
}
