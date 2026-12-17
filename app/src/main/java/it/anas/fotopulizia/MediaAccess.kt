package it.anas.fotopulizia

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size

data class MediaItem(
    val uri: Uri,
    val isVideo: Boolean,
    val displayName: String,
    val sizeBytes: Long,
    val dateMillis: Long,
    val relativePath: String
) {
    val key: String get() = uri.toString()
}

/** Stato di una riga MediaStore, cestino incluso. visible = false: riga non leggibile dall'app (non per forza inesistente). */
data class RowState(val visible: Boolean, val trashed: Boolean, val relativePath: String, val displayName: String = "")

object MediaAccess {
    private val LIST_PROJECTION = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_ADDED,
        MediaStore.MediaColumns.DATE_TAKEN,
        MediaStore.MediaColumns.RELATIVE_PATH
    )

    private val ROW_PROJECTION = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.IS_TRASHED,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.RELATIVE_PATH
    )

    /** I file piu' recenti accessibili (cestino escluso, comportamento predefinito di MediaStore). */
    fun queryRecent(resolver: ContentResolver, limit: Int): List<MediaItem> {
        val out = ArrayList<MediaItem>()
        val collections = listOf(
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to false,
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to true
        )
        for ((collection, isVideo) in collections) {
            val args = Bundle().apply {
                putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
                putStringArray(
                    ContentResolver.QUERY_ARG_SORT_COLUMNS,
                    arrayOf(MediaStore.MediaColumns.DATE_ADDED)
                )
                putInt(
                    ContentResolver.QUERY_ARG_SORT_DIRECTION,
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                )
            }
            try {
                resolver.query(collection, LIST_PROJECTION, args, null)?.use { c ->
                    val iId = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val iName = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val iSize = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                    val iAdded = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                    val iTaken = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_TAKEN)
                    val iPath = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                    while (c.moveToNext()) {
                        val id = c.getLong(iId)
                        val taken = if (c.isNull(iTaken)) 0L else c.getLong(iTaken)
                        val added = if (c.isNull(iAdded)) 0L else c.getLong(iAdded)
                        out.add(
                            MediaItem(
                                uri = android.content.ContentUris.withAppendedId(collection, id),
                                isVideo = isVideo,
                                displayName = c.getString(iName) ?: "",
                                sizeBytes = if (c.isNull(iSize)) 0L else c.getLong(iSize),
                                dateMillis = if (taken > 0L) taken else added * 1000L,
                                relativePath = c.getString(iPath) ?: ""
                            )
                        )
                    }
                }
            } catch (e: SecurityException) {
                // permesso mancante: elenco vuoto
            }
        }
        return out.sortedByDescending { it.dateMillis }.take(limit)
    }

    /** Rilegge una riga includendo il cestino: e' la verifica dello stato reale. */
    fun queryRow(resolver: ContentResolver, uri: Uri): RowState {
        val args = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
        }
        return try {
            resolver.query(uri, ROW_PROJECTION, args, null)?.use { c ->
                if (!c.moveToFirst()) {
                    RowState(false, false, "")
                } else {
                    val iTr = c.getColumnIndexOrThrow(MediaStore.MediaColumns.IS_TRASHED)
                    val iPath = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                    val iName = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    RowState(true, !c.isNull(iTr) && c.getInt(iTr) == 1, c.getString(iPath) ?: "", c.getString(iName) ?: "")
                }
            } ?: RowState(false, false, "")
        } catch (e: SecurityException) {
            RowState(false, false, "")
        } catch (e: IllegalArgumentException) {
            RowState(false, false, "")
        }
    }

    /** Aggiorna RELATIVE_PATH (richiede il permesso di scrittura ottenuto con createWriteRequest). Null = nessun errore. */
    fun setRelativePath(resolver: ContentResolver, uri: Uri, path: String): String? {
        return try {
            val values = ContentValues().apply { put(MediaStore.MediaColumns.RELATIVE_PATH, path) }
            val rows = resolver.update(uri, values, null, null)
            if (rows > 0) null else "0 righe aggiornate"
        } catch (e: Exception) {
            e.javaClass.simpleName + ": " + (e.message ?: "")
        }
    }

    fun loadThumb(resolver: ContentResolver, uri: Uri): Bitmap? =
        try {
            resolver.loadThumbnail(uri, Size(192, 192), null)
        } catch (e: Exception) {
            null
        }
}
