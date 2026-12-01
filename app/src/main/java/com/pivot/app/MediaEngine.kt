package com.pivot.app

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File

object MediaEngine {

    fun cancel() {
        try {
            FFmpegKit.cancel()
        } catch (_: Throwable) {
        }
    }

    /** level: 0 düşük, 1 orta, 2 yüksek. Kaydedilen dosyanın yolunu döndürür. */
    fun convert(ctx: Context, uri: Uri, toMp4: Boolean, level: Int, onProgress: (String) -> Unit): String {
        val name = Storage.displayName(ctx, uri)
        val base = name.substringBeforeLast('.', name)
        val stamp = System.nanoTime()
        val ext = if (toMp4) "mp4" else "mp3"
        val input = File(ctx.cacheDir, "in_$stamp")
        val output = File(ctx.cacheDir, "out_$stamp.$ext")
        try {
            onProgress(L.t("copying"))
            ctx.contentResolver.openInputStream(uri)!!.use { i -> input.outputStream().use { o -> i.copyTo(o) } }
            onProgress(L.t("encoding"))

            val attempts: List<List<String>> = if (toMp4) {
                val crf = listOf("30", "26", "21")[level]
                val br = listOf("1000k", "2500k", "6000k")[level]
                val q = listOf("8", "5", "2")[level]
                val vf = listOf("-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2")
                val audio = listOf("-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart")
                listOf(
                    vf + listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", crf) + audio,
                    vf + listOf("-c:v", "h264_mediacodec", "-b:v", br) + audio,
                    vf + listOf("-c:v", "mpeg4", "-q:v", q) + audio
                )
            } else {
                val kbps = listOf("128k", "192k", "320k")[level]
                listOf(listOf("-vn", "-c:a", "libmp3lame", "-b:a", kbps))
            }

            var lastLog = ""
            for (a in attempts) {
                if (output.exists()) output.delete()
                val args = ArrayList<String>()
                args.addAll(listOf("-y", "-i", input.absolutePath))
                args.addAll(a)
                args.add(output.absolutePath)
                val session = FFmpegKit.executeWithArguments(args.toTypedArray())
                if (ReturnCode.isCancel(session.returnCode)) throw IllegalStateException(L.t("cancelled"))
                if (ReturnCode.isSuccess(session.returnCode) && output.length() > 0) {
                    val saved = Storage.saveFile(ctx, "$base.$ext", output)
                    return Storage.FOLDER + "/" + saved
                }
                lastLog = session.allLogsAsString ?: ""
            }

            if (!toMp4 && lastLog.contains("libmp3lame", ignoreCase = true)) {
                throw IllegalStateException(L.t("err_mp3"))
            }
            throw IllegalStateException(L.t("err_fail") + "\n\n" + lastLog.takeLast(400))
        } finally {
            input.delete()
            output.delete()
        }
    }
}
