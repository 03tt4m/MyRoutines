package it.matteopinna.myroutines.feature.timer.domain

/** The preset used last comes first, the others keep their order. Used where only a few fit (shortcuts, tiles). */
fun List<TimerPreset>.lastUsedFirst(lastId: String?, limit: Int): List<TimerPreset> {
    val last = firstOrNull { it.id == lastId }
    return (listOfNotNull(last) + filter { it !== last }).take(limit.coerceAtLeast(0))
}
