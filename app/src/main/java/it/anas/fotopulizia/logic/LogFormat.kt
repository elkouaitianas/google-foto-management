package it.anas.fotopulizia.logic

import java.time.Instant

/** Testo del registro da condividere: una riga per voce, campi separati da " | ", con escape. */
object LogFormat {
    fun humanLine(e: LogEntry): String = listOf(
        Instant.ofEpochMilli(e.timestampMillis).toString(),
        e.operation.name,
        Escaper.escape(e.displayName),
        Escaper.escape(e.uri),
        e.sizeBytes.toString() + " B",
        Escaper.escape(e.relativePath),
        e.result.name,
        Escaper.escape(e.note)
    ).joinToString(" | ")

    fun report(entries: List<LogEntry>): String =
        entries.sortedBy { it.timestampMillis }.joinToString("\n") { humanLine(it) }
}
