package it.anas.fotopulizia.logic

/**
 * Decide l'esito dopo una risposta del sistema (systemOk) o dopo un'interruzione (systemOk = false).
 * "Non visibile" NON significa "fallito": con l'accesso parziale un file nel cestino puo' non essere leggibile.
 */
object Verdict {
    fun of(op: Operation, systemOk: Boolean, visible: Boolean, trashed: Boolean, atTarget: Boolean): OpResult =
        when (op) {
            Operation.TRASH -> when {
                visible && trashed -> OpResult.CONFIRMED
                !visible -> OpResult.UNVERIFIED
                else -> OpResult.ERROR
            }
            Operation.RESTORE -> when {
                visible && !trashed -> OpResult.CONFIRMED
                !visible && systemOk -> OpResult.UNVERIFIED
                else -> OpResult.ERROR
            }
            Operation.MOVE_ALBUM, Operation.MOVE_BACK -> when {
                visible && !trashed && atTarget -> OpResult.CONFIRMED
                !visible && systemOk -> OpResult.UNVERIFIED
                else -> OpResult.ERROR
            }
        }
}
