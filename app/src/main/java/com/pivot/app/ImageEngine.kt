package com.pivot.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

enum class ImgFmt(val ext: String, val label: String) {
    JPG("jpg", "JPG"), PNG("png", "PNG"), WEBP("webp", "WebP")
}

object ImageEngine {

    fun decode(ctx: Context, uri: Uri, maxSide: Int = 4096): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IllegalStateException("Görsel okunamadı / Could not read image")
        return rotateIfNeeded(ctx, uri, bmp)
    }

    private fun rotateIfNeeded(ctx: Context, uri: Uri, bmp: Bitmap): Bitmap {
        val orientation = try {
            ctx.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.postRotate(90f); m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.postRotate(270f); m.postScale(-1f, 1f)
            }
            else -> return bmp
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    fun scale(bmp: Bitmap, factor: Float): Bitmap {
        if (factor >= 0.999f) return bmp
        val w = max(1, (bmp.width * factor).toInt())
        val h = max(1, (bmp.height * factor).toInt())
        return Bitmap.createScaledBitmap(bmp, w, h, true)
    }

    private fun flattenWhite(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        c.drawBitmap(src, 0f, 0f, null)
        return out
    }

    fun encode(bmp: Bitmap, fmt: ImgFmt, quality: Int): ByteArray {
        val src = if (fmt == ImgFmt.JPG && bmp.hasAlpha()) flattenWhite(bmp) else bmp
        val cf = when (fmt) {
            ImgFmt.JPG -> Bitmap.CompressFormat.JPEG
            ImgFmt.PNG -> Bitmap.CompressFormat.PNG
            ImgFmt.WEBP ->
                if (Build.VERSION.SDK_INT >= 30) {
                    if (quality >= 100) Bitmap.CompressFormat.WEBP_LOSSLESS else Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
        }
        val out = ByteArrayOutputStream()
        src.compress(cf, quality.coerceIn(1, 100), out)
        return out.toByteArray()
    }

    /** Birden çok görseli A4 sayfalara yerleştirip tek PDF üretir. */
    fun imagesToPdf(ctx: Context, uris: List<Uri>, onProgress: (Int) -> Unit): ByteArray {
        val pdf = PdfDocument()
        try {
            uris.forEachIndexed { idx, u ->
                onProgress(idx + 1)
                val bmp = decode(ctx, u, 2480)
                val landscape = bmp.width > bmp.height
                val w = if (landscape) 842 else 595
                val h = if (landscape) 595 else 842
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, idx + 1).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)
                val s = min((w - 40f) / bmp.width, (h - 40f) / bmp.height)
                val dw = bmp.width * s
                val dh = bmp.height * s
                val l = (w - dw) / 2f
                val t = (h - dh) / 2f
                c.drawBitmap(bmp, null, RectF(l, t, l + dw, t + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                pdf.finishPage(page)
                bmp.recycle()
            }
            val out = ByteArrayOutputStream()
            pdf.writeTo(out)
            return out.toByteArray()
        } finally {
            pdf.close()
        }
    }

    /** PDF'in her sayfasını görsel olarak kaydeder; kaydedilen sayfa sayısını döndürür. */
    fun pdfToImages(
        ctx: Context, uri: Uri, fmt: ImgFmt, quality: Int, baseName: String,
        onProgress: (Int, Int) -> Unit
    ): Int {
        val pfd = ctx.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("PDF açılamadı / Could not open PDF")
        val renderer = PdfRenderer(pfd)
        try {
            val total = renderer.pageCount
            for (i in 0 until total) {
                onProgress(i + 1, total)
                val page = renderer.openPage(i)
                try {
                    val k = min(2f, 3000f / max(page.width, page.height))
                    val w = max(1, (page.width * k).toInt())
                    val h = max(1, (page.height * k).toInt())
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val bytes = encode(bmp, fmt, quality)
                    bmp.recycle()
                    val num = (i + 1).toString().padStart(3, '0')
                    Storage.save(ctx, baseName + "_" + num + "." + fmt.ext, bytes)
                } finally {
                    page.close()
                }
            }
            return total
        } finally {
            renderer.close()
            pfd.close()
        }
    }
}
