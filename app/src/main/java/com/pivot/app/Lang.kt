package com.pivot.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object L {
    var lang by mutableStateOf("tr")

    fun t(key: String): String {
        val p = D[key] ?: return key
        return if (lang == "tr") p.first else p.second
    }

    private val D: Map<String, Pair<String, String>> = mapOf(
        "app" to ("Pivot" to "Pivot"),
        "sub" to ("Dosyanın biçimini değiştir." to "Turn any file into another format."),
        "c_image" to ("Görsel Dönüştür" to "Convert Image"),
        "c_image_d" to ("JPG • PNG • WebP, boyut ve kalite ayarı" to "JPG • PNG • WebP, size and quality"),
        "c_img2pdf" to ("Görsel → PDF" to "Image → PDF"),
        "c_img2pdf_d" to ("Birden çok görseli tek PDF yap" to "Merge several images into one PDF"),
        "c_pdf2img" to ("PDF → Görsel" to "PDF → Image"),
        "c_pdf2img_d" to ("Her sayfayı ayrı görsel olarak kaydet" to "Save every page as an image"),
        "c_text" to ("Metin Dönüştür" to "Convert Text"),
        "c_text_d" to ("TXT • HTML • Markdown • CSV • JSON" to "TXT • HTML • Markdown • CSV • JSON"),
        "c_media" to ("MP3 / MP4" to "MP3 / MP4"),
        "c_media_d" to ("Ses ve video dönüştürme" to "Audio and video conversion"),
        "settings" to ("Ayarlar" to "Settings"),
        "theme" to ("Tema" to "Theme"),
        "t_sys" to ("Sistem" to "System"),
        "t_light" to ("Açık" to "Light"),
        "t_dark" to ("Koyu" to "Dark"),
        "language" to ("Dil" to "Language"),
        "close" to ("Kapat" to "Close"),
        "help" to ("Nasıl kullanılır?" to "How to use"),
        "help_body" to (
            "1. Ana ekrandan bir araç seç.\n2. Dosyanı seç ve hedef biçimi belirle.\n3. \"Dönüştür\" düğmesine dokun.\n\n" +
                "Dönüştürülen dosyalar telefonunun İndirilenler (Download) klasöründeki \"Pivot\" klasörüne kaydedilir.\n\n" +
                "Not: Ses ve video dönüştürme büyük dosyalarda uzun sürebilir ve pili tüketir. İşlem bitene kadar uygulamayı açık tut." to
                "1. Pick a tool on the home screen.\n2. Choose your file and the target format.\n3. Tap \"Convert\".\n\n" +
                "Converted files are saved to the \"Pivot\" folder inside your phone's Downloads.\n\n" +
                "Note: Audio and video conversion can take a while on large files and uses battery. Keep the app open until it finishes."
            ),
        "pick_img" to ("Görsel seç" to "Choose images"),
        "pick_pdf" to ("PDF seç" to "Choose a PDF"),
        "pick_file" to ("Dosya seç" to "Choose a file"),
        "pick_media" to ("Ses veya video seç" to "Choose audio or video"),
        "tap_to_pick" to ("Dokunarak seç" to "Tap to choose"),
        "n_selected" to ("dosya seçildi" to "file(s) selected"),
        "target" to ("Hedef biçim" to "Target format"),
        "source" to ("Kaynak biçim" to "Source format"),
        "auto" to ("Otomatik" to "Auto"),
        "quality" to ("Kalite" to "Quality"),
        "size" to ("Boyut" to "Size"),
        "level" to ("Kalite seviyesi" to "Quality level"),
        "low" to ("Düşük" to "Low"),
        "mid" to ("Orta" to "Medium"),
        "high" to ("Yüksek" to "High"),
        "convert" to ("Dönüştür" to "Convert"),
        "cancel" to ("İptal" to "Cancel"),
        "cancelled" to ("İşlem iptal edildi." to "Cancelled."),
        "working" to ("Çalışıyor…" to "Working…"),
        "copying" to ("Dosya hazırlanıyor…" to "Preparing file…"),
        "encoding" to ("Dönüştürülüyor… (büyük dosyalarda uzun sürebilir)" to "Converting… (may take a while for large files)"),
        "saved" to ("✓ Kaydedildi:" to "✓ Saved:"),
        "preview" to ("Önizleme" to "Preview"),
        "pages" to ("sayfa" to "pages"),
        "scale_pdf" to ("PDF çözünürlüğü" to "PDF resolution"),
        "err_mp3" to (
            "Bu FFmpeg sürümünde MP3 kodlayıcı (libmp3lame) yok. README'deki \"Sorun giderme\" bölümüne bak." to
                "This FFmpeg build has no MP3 encoder (libmp3lame). See \"Troubleshooting\" in the README."
            ),
        "err_fail" to ("Dönüştürme başarısız oldu." to "Conversion failed."),
        "media_note" to (
            "MP3: ses çıkarır/dönüştürür. MP4: video yeniden kodlanır (H.264 + AAC)." to
                "MP3: extracts/converts audio. MP4: re-encodes video (H.264 + AAC)."
            )
    )
}
