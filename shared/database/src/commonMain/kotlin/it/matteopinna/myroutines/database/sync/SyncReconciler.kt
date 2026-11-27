package it.matteopinna.myroutines.database.sync

/**
 * Fixes rows that derive from other rows once a download is merged, inside the same transaction: a feature
 * module registers one without depending on the sync module (ADR 0002). The timer uses it to rebuild a
 * session from its commands (ADR 0009).
 */
fun interface SyncReconciler {
    /** [changed] maps each table to the ids of its rows the download wrote. */
    fun afterApply(changed: Map<String, Set<String>>)
}
