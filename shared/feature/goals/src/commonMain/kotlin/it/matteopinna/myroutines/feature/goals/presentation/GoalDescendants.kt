package it.matteopinna.myroutines.feature.goals.presentation

import it.matteopinna.myroutines.feature.goals.domain.Goal

/** The goals below [id], at any depth: a compound goal cannot be put inside them. */
internal fun descendantsOf(id: String, goals: List<Goal>): Set<String> {
    val found = mutableSetOf<String>()
    var frontier = listOf(id)
    while (frontier.isNotEmpty()) {
        frontier = goals.filter { it.parentId in frontier && found.add(it.id) }.map { it.id }
    }
    return found
}
