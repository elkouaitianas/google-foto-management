package it.anas.fotopulizia.logic

/** Deriva dal registro cosa si puo' ripristinare. Un'azione conta se CONFIRMED o UNVERIFIED; un annullamento solo se CONFIRMED. */
object LogState {
    /** Ultima voce TRASH confermata per uri, non seguita da un RESTORE confermato. Piu' vecchie prima. */
    fun restorableTrashed(entries: List<LogEntry>): List<LogEntry> =
        derive(entries, Operation.TRASH, Operation.RESTORE)

    /** Ultima voce MOVE_ALBUM confermata per uri, non seguita da MOVE_BACK confermato. relativePath = percorso originale. */
    fun restorableMoved(entries: List<LogEntry>): List<LogEntry> =
        derive(entries, Operation.MOVE_ALBUM, Operation.MOVE_BACK)

    private fun derive(entries: List<LogEntry>, doOp: Operation, undoOp: Operation): List<LogEntry> {
        val active = LinkedHashMap<String, LogEntry>()
        for (e in entries.sortedBy { it.timestampMillis }) {
            val confirmed = e.result == OpResult.CONFIRMED
            val maybe = confirmed || e.result == OpResult.UNVERIFIED
            if (e.operation == doOp && maybe) active[e.uri] = e
            else if (e.operation == undoOp && confirmed) active.remove(e.uri)
        }
        return active.values.sortedBy { it.timestampMillis }
    }
}
