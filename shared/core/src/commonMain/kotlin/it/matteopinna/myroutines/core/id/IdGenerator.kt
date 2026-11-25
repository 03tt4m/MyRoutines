package it.matteopinna.myroutines.core.id

/** Produces stable global identifiers for every entity (spec §15: stable global UUID). */
fun interface IdGenerator {
    fun newId(): String
}
