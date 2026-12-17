package it.anas.fotopulizia.logic

/** Limite di selezione: nessuna selezione iniziale, niente "seleziona tutto". */
object SelectionLogic {
    const val MAX_SELECTED = 6

    data class ToggleResult(val selection: List<String>, val rejected: Boolean)

    fun toggle(current: List<String>, key: String, max: Int = MAX_SELECTED): ToggleResult {
        if (key in current) return ToggleResult(current.filter { it != key }, false)
        if (current.size >= max) return ToggleResult(current, true)
        return ToggleResult(current + key, false)
    }

    /** Vero solo se la selezione e' tra 1 e il massimo. */
    fun canOperate(count: Int, max: Int = MAX_SELECTED): Boolean = count in 1..max

    /** Dopo un ricaricamento: tiene solo le chiavi ancora disponibili, senza doppioni, entro il massimo. */
    fun sanitize(saved: Collection<String>, available: Set<String>, max: Int = MAX_SELECTED): List<String> =
        saved.distinct().filter { it in available }.take(max)

    /** Un'operazione tocca al massimo [max] elementi per volta. */
    fun <T> limitBatch(items: List<T>, max: Int = MAX_SELECTED): List<T> = items.take(max)
}
