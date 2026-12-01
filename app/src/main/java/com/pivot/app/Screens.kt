package com.pivot.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------- Ortak durum ve bileşenler ----------

class OpState {
    var busy by mutableStateOf(false)
    var msg by mutableStateOf<String?>(null)
    var error by mutableStateOf(false)
    var progress by mutableStateOf("")
    private var job: Job? = null

    fun run(scope: CoroutineScope, block: suspend OpState.() -> String) {
        busy = true; msg = null; error = false; progress = ""
        job = scope.launch {
            try {
                msg = withContext(Dispatchers.IO) { block(this@OpState) }
            } catch (e: CancellationException) {
                error = true; msg = L.t("cancelled")
            } catch (e: Throwable) {
                error = true; msg = e.message ?: e.toString()
            } finally {
                busy = false
            }
        }
    }

    fun cancel() {
        MediaEngine.cancel()
        job?.cancel()
    }
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Chips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o ->
            FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(o) })
        }
    }
}

@Composable
fun PickCard(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Lime).padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(emoji, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ConvertButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(12.dp)
    ) { Text(L.t("convert"), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun StatusView(st: OpState) {
    if (st.busy) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp)
            Spacer(Modifier.width(12.dp))
            Text(if (st.progress.isEmpty()) L.t("working") else st.progress, color = MaterialTheme.colorScheme.onBackground)
        }
    }
    val m = st.msg
    if (m != null) {
        val bg = if (st.error) Color(0xFFFFDAD6) else MaterialTheme.colorScheme.surfaceVariant
        val fg = if (st.error) Color(0xFF410002) else MaterialTheme.colorScheme.onSurface
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .padding(14.dp)
        ) { Text(m, color = fg, fontSize = 14.sp) }
    }
}

// ---------- 1) Görsel dönüştür ----------

@Composable
fun ImageScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember { OpState() }
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var fmt by remember { mutableStateOf(0) }
    var quality by remember { mutableStateOf(90f) }
    var scale by remember { mutableStateOf(100f) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris = it }

    Page {
        PickCard(
            "IMG", L.t("pick_img"),
            if (uris.isEmpty()) L.t("tap_to_pick") else uris.size.toString() + " " + L.t("n_selected")
        ) { picker.launch(arrayOf("image/*")) }

        SectionLabel(L.t("target"))
        Chips(ImgFmt.values().map { it.label }, fmt) { fmt = it }

        if (fmt != 1) {
            SectionLabel(L.t("quality") + ": " + quality.toInt())
            Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f)
        }
        SectionLabel(L.t("size") + ": " + scale.toInt() + "%")
        Slider(value = scale, onValueChange = { scale = it }, valueRange = 10f..100f)

        ConvertButton(uris.isNotEmpty() && !st.busy) {
            val list = uris
            val f = ImgFmt.values()[fmt]
            val q = quality.toInt()
            val sc = scale / 100f
            st.run(scope) {
                var n = 0
                for (u in list) {
                    progress = (n + 1).toString() + "/" + list.size
                    val bmp = ImageEngine.decode(ctx, u)
                    val scaled = ImageEngine.scale(bmp, sc)
                    val bytes = ImageEngine.encode(scaled, f, q)
                    val base = Storage.displayName(ctx, u).substringBeforeLast('.')
                    Storage.save(ctx, base + "." + f.ext, bytes)
                    n++
                }
                L.t("saved") + " " + Storage.FOLDER + " (" + n + ")"
            }
        }
        StatusView(st)
    }
}

// ---------- 2) Görsel → PDF ----------

@Composable
fun ImagesToPdfScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember { OpState() }
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris = it }

    Page {
        PickCard(
            "IMG", L.t("pick_img"),
            if (uris.isEmpty()) L.t("tap_to_pick") else uris.size.toString() + " " + L.t("n_selected")
        ) { picker.launch(arrayOf("image/*")) }

        ConvertButton(uris.isNotEmpty() && !st.busy) {
            val list = uris
            st.run(scope) {
                val bytes = ImageEngine.imagesToPdf(ctx, list) { progress = it.toString() + "/" + list.size }
                val first = Storage.displayName(ctx, list[0]).substringBeforeLast('.')
                val name = if (list.size == 1) first else first + "_+" + (list.size - 1)
                val saved = Storage.save(ctx, name + ".pdf", bytes)
                L.t("saved") + " " + Storage.FOLDER + "/" + saved
            }
        }
        StatusView(st)
    }
}

// ---------- 3) PDF → Görsel ----------

@Composable
fun PdfToImagesScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember { OpState() }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var fmt by remember { mutableStateOf(1) }
    var quality by remember { mutableStateOf(90f) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            uri = u; name = Storage.displayName(ctx, u)
        }
    }

    Page {
        PickCard("PDF", L.t("pick_pdf"), if (uri == null) L.t("tap_to_pick") else name) {
            picker.launch(arrayOf("application/pdf"))
        }
        SectionLabel(L.t("target"))
        Chips(ImgFmt.values().map { it.label }, fmt) { fmt = it }
        if (fmt != 1) {
            SectionLabel(L.t("quality") + ": " + quality.toInt())
            Slider(value = quality, onValueChange = { quality = it }, valueRange = 10f..100f)
        }

        ConvertButton(uri != null && !st.busy) {
            val u = uri!!
            val f = ImgFmt.values()[fmt]
            val q = quality.toInt()
            val base = name.substringBeforeLast('.')
            st.run(scope) {
                val n = ImageEngine.pdfToImages(ctx, u, f, q, base) { i, total ->
                    progress = i.toString() + "/" + total
                }
                L.t("saved") + " " + Storage.FOLDER + " (" + n + " " + L.t("pages") + ")"
            }
        }
        StatusView(st)
    }
}

// ---------- 4) Metin dönüştür ----------

@Composable
fun TextScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember { OpState() }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var src by remember { mutableStateOf(-1) }
    var dst by remember { mutableStateOf(0) }
    var preview by remember { mutableStateOf("") }
    val fmts = TFmt.values()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            uri = u; name = Storage.displayName(ctx, u); preview = ""
        }
    }

    Page {
        PickCard("Aa", L.t("pick_file"), if (uri == null) L.t("tap_to_pick") else name) {
            picker.launch(arrayOf("*/*"))
        }
        SectionLabel(L.t("source"))
        Chips(listOf(L.t("auto")) + fmts.map { it.label }, src + 1) { src = it - 1 }
        SectionLabel(L.t("target"))
        Chips(fmts.map { it.label }, dst) { dst = it }

        ConvertButton(uri != null && !st.busy) {
            val u = uri!!
            val nm = name
            val from = if (src < 0) (TFmt.fromName(nm) ?: TFmt.TXT) else fmts[src]
            val to = fmts[dst]
            st.run(scope) {
                val text = ctx.contentResolver.openInputStream(u)!!.use { String(it.readBytes(), Charsets.UTF_8) }
                val out = TextConv.convert(text, from, to)
                preview = out.take(1500)
                val saved = Storage.save(ctx, nm.substringBeforeLast('.', nm) + "." + to.ext, out.toByteArray(Charsets.UTF_8))
                L.t("saved") + " " + Storage.FOLDER + "/" + saved
            }
        }
        StatusView(st)

        if (preview.isNotEmpty()) {
            SectionLabel(L.t("preview"))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp)
            ) {
                Text(preview, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// ---------- 5) MP3 / MP4 ----------

@Composable
fun MediaScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember { OpState() }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf(0) }
    var level by remember { mutableStateOf(1) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            uri = u; name = Storage.displayName(ctx, u)
        }
    }

    Page {
        PickCard("A/V", L.t("pick_media"), if (uri == null) L.t("tap_to_pick") else name) {
            picker.launch(arrayOf("audio/*", "video/*"))
        }
        SectionLabel(L.t("target"))
        Chips(listOf("MP3", "MP4"), target) { target = it }
        SectionLabel(L.t("level"))
        val labels = if (target == 0) {
            listOf(L.t("low") + " (128k)", L.t("mid") + " (192k)", L.t("high") + " (320k)")
        } else {
            listOf(L.t("low"), L.t("mid"), L.t("high"))
        }
        Chips(labels, level) { level = it }
        Text(L.t("media_note"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        ConvertButton(uri != null && !st.busy) {
            val u = uri!!
            val mp4 = target == 1
            val lv = level
            st.run(scope) {
                val saved = MediaEngine.convert(ctx, u, mp4, lv) { progress = it }
                L.t("saved") + " " + saved
            }
        }
        if (st.busy) {
            OutlinedButton(
                onClick = { st.cancel() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) { Text(L.t("cancel")) }
        }
        StatusView(st)
    }
}
