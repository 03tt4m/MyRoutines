package it.matteopinna.myroutines.database.sync

internal enum class MergeResult { APPLIED, CONFLICT_APPLIED, CONFLICT_KEPT, UNCHANGED }

/** What a batch of downloaded rows did. */
internal class MergeTally {
    var applied = 0
    var conflicts = 0
    var skipped = 0
    val touched = mutableSetOf<String>()
    val written = mutableMapOf<String, MutableSet<String>>()

    fun count(result: MergeResult, remote: SyncRow) {
        if (result == MergeResult.CONFLICT_APPLIED || result == MergeResult.CONFLICT_KEPT) conflicts++
        if (result == MergeResult.APPLIED || result == MergeResult.CONFLICT_APPLIED) {
            applied++
            touched += remote.table
            written.getOrPut(remote.table) { mutableSetOf() } += remote.id
        }
    }
}
