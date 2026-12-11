package it.matteopinna.myroutines.feature.calendar.domain.planner

/** The same candidates, each told where the user put it in [order]. */
fun List<Scored>.arranged(order: List<String>): List<Scored> =
    map { scored -> scored.copy(rank = order.indexOf(scored.candidate.id).takeIf { it >= 0 }) }

/** The priorities as shown: the user's order first, the rest by score. */
fun List<Scored>.inShownOrder(): List<Scored> =
    sortedWith(compareBy<Scored> { it.rank ?: Int.MAX_VALUE }.thenByDescending { it.score })

/**
 * The order to keep after moving the priority at [from] to [to] in [ids], as shown. Only what the user placed
 * is kept: down to the last row touched now or before ([lastPinned]); the rest stays by score.
 */
fun movedOrder(ids: List<String>, from: Int, to: Int, lastPinned: Int): List<String> {
    if (from !in ids.indices || to !in ids.indices || from == to) return ids.take(lastPinned + 1)
    val moved = ids.toMutableList().apply { add(to, removeAt(from)) }
    return moved.take(maxOf(from, to, lastPinned) + 1)
}
