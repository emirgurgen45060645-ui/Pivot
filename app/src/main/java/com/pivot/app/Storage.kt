package com.pivot.app

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File

object Storage {
    const val FOLDER = "Download/Pivot"

    fun displayName(ctx: Context, uri: Uri): String {
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getString(0)
                    if (!n.isNullOrBlank()) return n
                }
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "dosya"
    }

    private fun mimeFor(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    private fun insert(ctx: Context, name: String): Uri {
        val v = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeFor(name))
            put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDER)
        }
        return ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
            ?: throw IllegalStateException("Dosya oluşturulamadı / Could not create file")
    }

    /** Baytları İndirilenler/Pivot altına yazar, son dosya adını döndürür. */
    fun save(ctx: Context, name: String, bytes: ByteArray): String {
        val uri = insert(ctx, name)
        ctx.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
        return displayName(ctx, uri)
    }

    fun saveFile(ctx: Context, name: String, file: File): String {
        val uri = insert(ctx, name)
        ctx.contentResolver.openOutputStream(uri)!!.use { o -> file.inputStream().use { it.copyTo(o) } }
        return displayName(ctx, uri)
    }
}
