package it.anas.fotopulizia.logic

object PathLogic {
    const val ALBUM_PATH = "DCIM/Da eliminare/"

    fun normalize(p: String): String {
        val t = p.trim().trimStart('/').trimEnd('/')
        return if (t.isEmpty()) "" else "$t/"
    }

    private val MOVABLE_ROOTS = listOf("DCIM/", "Pictures/", "Movies/")

    /** Si spostano solo file da cartelle pubbliche in cui potranno poi tornare (non Android/media/... di altre app). */
    fun canMoveToAlbum(p: String): Boolean {
        val n = normalize(p)
        return !same(n, ALBUM_PATH) && MOVABLE_ROOTS.any { n.startsWith(it, ignoreCase = true) }
    }

    /** Confronto tollerante a barra finale/iniziale e maiuscole. Un percorso vuoto non coincide mai. */
    fun same(a: String, b: String): Boolean {
        val na = normalize(a)
        val nb = normalize(b)
        return na.isNotEmpty() && na.equals(nb, ignoreCase = true)
    }
}
