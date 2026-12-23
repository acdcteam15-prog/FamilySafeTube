package com.example.familysafetube

/** Remembers how the last sync went, for the status card in Settings. */
object SyncReport {
    data class Last(val time: Long, val ok: Boolean, val newFiles: Int, val removed: Int, val failed: Int)

    fun record(ok: Boolean, newFiles: Int, removed: Int, failed: Int, store: PrefsStore = AppGraph.settings, now: Long = System.currentTimeMillis()) {
        store.edit {
            it[Keys.SYNC_LAST_TS] = now
            it[Keys.SYNC_LAST_OK] = ok
            it[Keys.SYNC_LAST_NEW] = newFiles
            it[Keys.SYNC_LAST_REMOVED] = removed
            it[Keys.SYNC_LAST_FAILED] = failed
        }
    }

    /** The sync stopped before it could finish (no network, sign-in problem). */
    fun recordFailure(store: PrefsStore = AppGraph.settings, now: Long = System.currentTimeMillis()) =
        record(ok = false, newFiles = 0, removed = 0, failed = 0, store = store, now = now)

    /** Null when no sync has run yet. */
    fun last(store: PrefsStore = AppGraph.settings): Last? {
        val time = store.getOr(Keys.SYNC_LAST_TS, 0L)
        if (time == 0L) return null
        return Last(
            time, store.getOr(Keys.SYNC_LAST_OK, false), store.getOr(Keys.SYNC_LAST_NEW, 0),
            store.getOr(Keys.SYNC_LAST_REMOVED, 0), store.getOr(Keys.SYNC_LAST_FAILED, 0)
        )
    }
}
