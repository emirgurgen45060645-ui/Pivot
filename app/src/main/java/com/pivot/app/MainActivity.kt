package com.pivot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Screen(val titleKey: String, val glyph: String) {
    HOME("app", ""),
    IMAGE("c_image", "IMG"),
    IMG2PDF("c_img2pdf", "→PDF"),
    PDF2IMG("c_pdf2img", "PDF→"),
    TEXT("c_text", "Aa"),
    MEDIA("c_media", "A/V")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("pivot", MODE_PRIVATE)
        L.lang = prefs.getString("lang", "tr") ?: "tr"
        setContent {
            var themeMode by remember { mutableStateOf(prefs.getInt("theme", 0)) }
            val dark = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            PivotTheme(dark) {
                AppRoot(
                    themeMode = themeMode,
                    onTheme = { themeMode = it; prefs.edit().putInt("theme", it).apply() },
                    onLang = { L.lang = it; prefs.edit().putString("lang", it).apply() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(themeMode: Int, onTheme: (Int) -> Unit, onLang: (String) -> Unit) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var showHelp by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(L.t(screen.titleKey), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace) },
                navigationIcon = {
                    if (screen != Screen.HOME) {
                        IconButton(onClick = { screen = Screen.HOME }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showHelp = true }) {
                        Text("?", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (screen) {
                Screen.HOME -> Home { screen = it }
                Screen.IMAGE -> ImageScreen()
                Screen.IMG2PDF -> ImagesToPdfScreen()
                Screen.PDF2IMG -> PdfToImagesScreen()
                Screen.TEXT -> TextScreen()
                Screen.MEDIA -> MediaScreen()
            }
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text(L.t("close")) } },
            title = { Text(L.t("help")) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(L.t("help_body")) } }
        )
    }
    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text(L.t("close")) } },
            title = { Text(L.t("settings")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(L.t("theme"))
                    Chips(listOf(L.t("t_sys"), L.t("t_light"), L.t("t_dark")), themeMode, onTheme)
                    SectionLabel(L.t("language"))
                    Chips(listOf("Türkçe", "English"), if (L.lang == "tr") 0 else 1) { onLang(if (it == 0) "tr" else "en") }
                }
            }
        )
    }
}

@Composable
fun Home(onOpen: (Screen) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(L.t("sub"), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f), fontSize = 15.sp)
        Screen.values().filter { it != Screen.HOME }.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { s -> Tile(s, Modifier.weight(1f)) { onOpen(s) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun Tile(s: Screen, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .height(150.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Lime).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(s.glyph, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
        }
        Column {
            Text(L.t(s.titleKey), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(L.t(s.titleKey + "_d"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
