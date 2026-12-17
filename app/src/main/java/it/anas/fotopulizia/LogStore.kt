package it.anas.fotopulizia

import android.content.Context
import it.anas.fotopulizia.logic.LogCodec
import it.anas.fotopulizia.logic.LogEntry
import it.anas.fotopulizia.logic.PendingCodec
import it.anas.fotopulizia.logic.PendingOp
import java.io.File
import java.io.FileOutputStream

/** Registro e operazione in sospeso su disco. Chiamare SOLO da thread in background. */
object LogStore {
    private val lock = Any()

    private fun logFile(ctx: Context) = File(ctx.filesDir, "registro.txt")
    private fun pendingFile(ctx: Context) = File(ctx.filesDir, "in_sospeso.txt")
    private fun pendingTmp(ctx: Context) = File(ctx.filesDir, "in_sospeso.tmp")

    fun append(ctx: Context, entries: List<LogEntry>) {
        if (entries.isEmpty()) return
        val text = entries.joinToString(separator = "") { LogCodec.serialize(it) + "\n" }
        synchronized(lock) {
            FileOutputStream(logFile(ctx), true).use { os ->
                os.write(text.toByteArray(Charsets.UTF_8))
                os.flush()
                os.fd.sync()
            }
        }
    }

    fun readAll(ctx: Context): List<LogEntry> = synchronized(lock) {
        val f = logFile(ctx)
        if (!f.exists()) emptyList() else LogCodec.parseAll(f.readLines(Charsets.UTF_8))
    }

    fun writePending(ctx: Context, p: PendingOp) = synchronized(lock) {
        val tmp = pendingTmp(ctx)
        FileOutputStream(tmp).use { os ->
            os.write(PendingCodec.encode(p).toByteArray(Charsets.UTF_8))
            os.flush()
            os.fd.sync()
        }
        if (!tmp.renameTo(pendingFile(ctx))) {
            throw java.io.IOException("rename failed")
        }
    }

    fun readPending(ctx: Context): PendingOp? = synchronized(lock) {
        val f = pendingFile(ctx)
        if (!f.exists()) null else PendingCodec.decode(f.readText(Charsets.UTF_8))
    }

    /** Cancella solo il file interno dell'operazione in sospeso (non tocca i media). */
    fun clearPending(ctx: Context) {
        synchronized(lock) {
            pendingFile(ctx).delete()
            pendingTmp(ctx).delete()
        }
    }
}
