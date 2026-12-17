package it.anas.fotopulizia.logic

data class PendingItem(
    val uri: String,
    val displayName: String,
    val sizeBytes: Long,
    /** Percorso prima dell'operazione. */
    val relativePath: String,
    /** Solo per MOVE_*: percorso di destinazione. */
    val targetPath: String = ""
)

data class PendingOp(val operation: Operation, val startedMillis: Long, val items: List<PendingItem>)

/** Operazione in corso (finestra di sistema aperta): salvata su disco e in onSaveInstanceState. */
object PendingCodec {
    private const val MAGIC = "P1"

    fun encode(p: PendingOp): String {
        val sb = StringBuilder()
        sb.append(MAGIC).append('\t').append(p.operation.name).append('\t').append(p.startedMillis).append('\n')
        for (i in p.items) {
            sb.append(Escaper.escape(i.uri)).append('\t')
                .append(Escaper.escape(i.displayName)).append('\t')
                .append(i.sizeBytes).append('\t')
                .append(Escaper.escape(i.relativePath)).append('\t')
                .append(Escaper.escape(i.targetPath)).append('\n')
        }
        return sb.toString()
    }

    fun decode(text: String): PendingOp? {
        val lines = text.split('\n').filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        val h = lines[0].split('\t')
        if (h.size != 3 || h[0] != MAGIC) return null
        val op = try {
            Operation.valueOf(h[1])
        } catch (e: IllegalArgumentException) {
            return null
        }
        val started = h[2].toLongOrNull() ?: return null
        val items = ArrayList<PendingItem>()
        for (line in lines.drop(1)) {
            val p = line.split('\t')
            if (p.size != 5) return null
            val uri = Escaper.unescape(p[0]) ?: return null
            val name = Escaper.unescape(p[1]) ?: return null
            val size = p[2].toLongOrNull() ?: return null
            val path = Escaper.unescape(p[3]) ?: return null
            val target = Escaper.unescape(p[4]) ?: return null
            items.add(PendingItem(uri, name, size, path, target))
        }
        if (items.isEmpty()) return null
        return PendingOp(op, started, items)
    }
}
