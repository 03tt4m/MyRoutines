package it.matteopinna.myroutines.core.storage

/**
 * One quick sync pass, for code that has to read what another device just wrote: the backup alarm of a timer
 * reads whether the other device already sounded (E-A8-3). Bound by the sync module; returns when the pass ends.
 */
fun interface CloudRefresh {
    suspend fun refresh()
}
