package it.anas.fotopulizia

import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.provider.MediaStore
import it.anas.fotopulizia.logic.LogEntry
import it.anas.fotopulizia.logic.OpResult
import it.anas.fotopulizia.logic.Operation
import it.anas.fotopulizia.logic.PathLogic
import it.anas.fotopulizia.logic.PendingItem
import it.anas.fotopulizia.logic.PendingOp
import it.anas.fotopulizia.logic.Verdict

enum class Outcome { OK, CANCELED, UNKNOWN }

/**
 * Costruzione delle richieste di sistema e verifica dello stato reale.
 * Nessuna eliminazione definitiva: solo cestino (reversibile) e cambio di cartella.
 * Tutte le funzioni qui sotto vanno chiamate da un thread in background.
 */
object Ops {
    fun label(ctx: Context, op: Operation): String = ctx.getString(
        when (op) {
            Operation.TRASH -> R.string.op_trash
            Operation.RESTORE -> R.string.op_restore
            Operation.MOVE_ALBUM -> R.string.op_album
            Operation.MOVE_BACK -> R.string.op_back
        }
    )

    fun buildSender(ctx: Context, p: PendingOp): IntentSender {
        val uris = p.items.map { Uri.parse(it.uri) }
        val resolver = ctx.contentResolver
        val pi = when (p.operation) {
            Operation.TRASH -> MediaStore.createTrashRequest(resolver, uris, true)
            Operation.RESTORE -> MediaStore.createTrashRequest(resolver, uris, false)
            Operation.MOVE_ALBUM, Operation.MOVE_BACK -> MediaStore.createWriteRequest(resolver, uris)
        }
        return pi.intentSender
    }

    /**
     * Per MOVE_BACK: scarta (e registra come errore) i file non piu' leggibili.
     * RESTORE non viene filtrato: un file nel cestino puo' non essere visibile all'app ma comunque ripristinabile.
     * Restituisce l'operazione ridotta (null se non resta nulla).
     */
    fun prefilter(ctx: Context, p: PendingOp): PendingOp? {
        if (p.operation != Operation.MOVE_BACK) return p
        val resolver = ctx.contentResolver
        val keep = ArrayList<PendingItem>()
        val skipped = ArrayList<LogEntry>()
        val now = System.currentTimeMillis()
        for (item in p.items) {
            if (MediaAccess.queryRow(resolver, Uri.parse(item.uri)).visible) {
                keep.add(item)
            } else {
                skipped.add(
                    LogEntry(
                        now, p.operation, item.displayName, item.uri, item.sizeBytes,
                        item.relativePath, OpResult.ERROR, ctx.getString(R.string.note_missing_before)
                    )
                )
            }
        }
        if (skipped.isNotEmpty()) LogStore.append(ctx, skipped)
        return if (keep.isEmpty()) null else p.copy(items = keep)
    }

    /** Registra l'esito (verificando lo stato reale), cancella l'operazione in sospeso, restituisce il riepilogo. */
    fun process(ctx: Context, p: PendingOp, outcome: Outcome): String {
        val now = System.currentTimeMillis()
        val entries = ArrayList<LogEntry>()
        for (item in p.items) {
            val uri = Uri.parse(item.uri)
            val (result, note) = evaluate(ctx, p.operation, item, uri, outcome)
            entries.add(
                LogEntry(now, p.operation, item.displayName, item.uri, item.sizeBytes, item.relativePath, result, note)
            )
        }
        LogStore.append(ctx, entries)
        LogStore.clearPending(ctx)
        return summarize(ctx, p.operation, entries)
    }

    /** Fallimento prima o durante l'apertura della finestra di sistema. */
    fun logFailure(ctx: Context, p: PendingOp, reason: String): String {
        val now = System.currentTimeMillis()
        val note = ctx.getString(R.string.note_launch_failed, reason)
        val entries = p.items.map {
            LogEntry(now, p.operation, it.displayName, it.uri, it.sizeBytes, it.relativePath, OpResult.ERROR, note)
        }
        LogStore.append(ctx, entries)
        LogStore.clearPending(ctx)
        return summarize(ctx, p.operation, entries)
    }

    private fun describe(ctx: Context, st: RowState): String = when {
        !st.visible -> ctx.getString(R.string.state_missing)
        st.trashed -> ctx.getString(R.string.state_trashed)
        else -> ctx.getString(R.string.state_visible, st.relativePath)
    }

    private fun evaluate(
        ctx: Context,
        op: Operation,
        item: PendingItem,
        uri: Uri,
        outcome: Outcome
    ): Pair<OpResult, String> {
        val resolver = ctx.contentResolver
        if (outcome == Outcome.CANCELED) {
            val st = MediaAccess.queryRow(resolver, uri)
            return OpResult.CANCELLED to ctx.getString(R.string.note_cancelled, describe(ctx, st))
        }
        val systemOk = outcome == Outcome.OK
        val isMove = op == Operation.MOVE_ALBUM || op == Operation.MOVE_BACK
        val target = if (op == Operation.MOVE_ALBUM) PathLogic.ALBUM_PATH else item.targetPath
        if (isMove && target.isBlank()) return OpResult.ERROR to ctx.getString(R.string.note_no_target)

        val err = if (isMove && systemOk) MediaAccess.setRelativePath(resolver, uri, target) else null
        val st = MediaAccess.queryRow(resolver, uri)
        val result = Verdict.of(op, systemOk && err == null, st.visible, st.trashed, isMove && PathLogic.same(st.relativePath, target))
        val parts = ArrayList<String>()
        if (!systemOk) parts.add(ctx.getString(R.string.note_interrupted))
        if (err != null) parts.add(ctx.getString(R.string.note_update_failed, err))
        parts.add(
            when (result) {
                OpResult.CONFIRMED -> ctx.getString(R.string.note_verified, describe(ctx, st))
                OpResult.UNVERIFIED -> ctx.getString(R.string.note_unverified)
                else -> ctx.getString(R.string.note_failed, describe(ctx, st))
            }
        )
        if (isMove && st.visible && st.displayName.isNotEmpty() && st.displayName != item.displayName) {
            parts.add(ctx.getString(R.string.note_renamed, st.displayName))
        }
        return result to parts.joinToString("; ")
    }

    private fun summarize(ctx: Context, op: Operation, entries: List<LogEntry>): String {
        val ok = entries.count { it.result == OpResult.CONFIRMED }
        val unver = entries.count { it.result == OpResult.UNVERIFIED }
        val canc = entries.count { it.result == OpResult.CANCELLED }
        val err = entries.count { it.result == OpResult.ERROR }
        val sb = StringBuilder(ctx.getString(R.string.outcome_header, label(ctx, op), ok, unver, canc, err))
        for (e in entries) {
            sb.append('\n').append(ctx.getString(R.string.outcome_item, e.displayName, e.note))
        }
        return sb.toString()
    }
}
