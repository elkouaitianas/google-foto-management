package it.anas.fotopulizia.logic

enum class Operation { TRASH, RESTORE, MOVE_ALBUM, MOVE_BACK }

/** UNVERIFIED: forse riuscita, ma lo stato del file non e' leggibile dall'app. */
enum class OpResult { CONFIRMED, UNVERIFIED, CANCELLED, ERROR }

/**
 * Una riga del registro. relativePath e' il percorso PRIMA dell'operazione
 * (per MOVE_ALBUM e' quindi il percorso originale del file).
 */
data class LogEntry(
    val timestampMillis: Long,
    val operation: Operation,
    val displayName: String,
    val uri: String,
    val sizeBytes: Long,
    val relativePath: String,
    val result: OpResult,
    val note: String = ""
)

/** Escape/unescape per tenere ogni record su una sola riga (tab e a capo nei nomi). */
object Escaper {
    fun escape(s: String): String {
        val sb = StringBuilder(s.length + 8)
        for (c in s) {
            when (c) {
                '\\' -> sb.append("\\\\")
                '\t' -> sb.append("\\t")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Restituisce null se la sequenza di escape e' malformata. */
    fun unescape(s: String): String? {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\') {
                if (i + 1 >= s.length) return null
                when (s[i + 1]) {
                    '\\' -> sb.append('\\')
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    else -> return null
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}

object LogCodec {
    private const val FIELDS = 8

    fun serialize(e: LogEntry): String = listOf(
        e.timestampMillis.toString(),
        e.operation.name,
        Escaper.escape(e.displayName),
        Escaper.escape(e.uri),
        e.sizeBytes.toString(),
        Escaper.escape(e.relativePath),
        e.result.name,
        Escaper.escape(e.note)
    ).joinToString("\t")

    /** Una riga -> voce, oppure null se la riga e' vuota o malformata. */
    fun parse(line: String): LogEntry? {
        if (line.isEmpty()) return null
        val p = line.split('\t')
        if (p.size != FIELDS) return null
        val ts = p[0].toLongOrNull() ?: return null
        val op = enumOrNull<Operation>(p[1]) ?: return null
        val name = Escaper.unescape(p[2]) ?: return null
        val uri = Escaper.unescape(p[3]) ?: return null
        val size = p[4].toLongOrNull() ?: return null
        val path = Escaper.unescape(p[5]) ?: return null
        val res = enumOrNull<OpResult>(p[6]) ?: return null
        val note = Escaper.unescape(p[7]) ?: return null
        return LogEntry(ts, op, name, uri, size, path, res, note)
    }

    fun parseAll(lines: List<String>): List<LogEntry> = lines.mapNotNull { parse(it) }

    private inline fun <reified T : Enum<T>> enumOrNull(s: String): T? =
        try {
            enumValueOf<T>(s)
        } catch (e: IllegalArgumentException) {
            null
        }
}
