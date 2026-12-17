package it.anas.fotopulizia.logic

/** Formattazione dimensioni senza dipendere dal Locale (virgola decimale all'italiana). */
object SizeFormat {
    private val UNITS = arrayOf("B", "KB", "MB", "GB")

    fun format(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        var idx = 0
        var divisor = 1L
        while (idx < UNITS.size - 1 && bytes >= divisor * 1024L) {
            divisor *= 1024L
            idx++
        }
        var whole = bytes / divisor
        val rem = bytes % divisor
        var tenths = (rem * 10L + divisor / 2L) / divisor
        if (tenths >= 10L) {
            whole += 1
            tenths = 0
        }
        if (whole >= 1024L && idx < UNITS.size - 1) {
            whole = 1
            tenths = 0
            idx++
        }
        return "$whole,$tenths ${UNITS[idx]}"
    }
}
