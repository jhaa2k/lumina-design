package com.lumina.design

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

var Bg by mutableStateOf(Color(0xFF0B0B0E))
var Card by mutableStateOf(Color(0xFF1C1C22))
var Lime by mutableStateOf(Color(0xFFB69CFF))
val Glass = Color(0xD11A1A1F)
val Muted = Color(0xFF9A9AA2)
val Poppins = FontFamily(Font(R.font.poppins_regular), Font(R.font.poppins_semibold, FontWeight.SemiBold), Font(R.font.poppins_bold, FontWeight.Bold))

private fun Intent.videoUri(): Uri? = when (action) {
    Intent.ACTION_VIEW -> data
    Intent.ACTION_SEND -> @Suppress("DEPRECATION") (getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
    else -> null
}

class MainActivity : ComponentActivity() {
    private var video by mutableStateOf<Uri?>(null)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 701)
        }
        if (!settings().contains("Accent color")) settings().edit().putString("Accent color", "Violet").apply()
        applyAccent(settings().getString("Accent color", "Violet") ?: "Violet")
        when (settings().getString("Theme mode", "Dark")) {
            "AMOLED" -> { Bg = Color.Black; Card = Color(0xFF101014) }
            "Light" -> { Bg = Color(0xFFF4F5F0); Card = Color.White }
            else -> { Bg = Color(0xFF0B0B0E); Card = Color(0xFF1C1C22) }
        }
        if (b == null) video = intent.videoUri()
        setContent {
            MaterialTheme(darkColorScheme(primary = Lime, onPrimary = Bg, secondaryContainer = Card)) {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = Poppins, color = if (Bg == Color(0xFFF4F5F0)) Color(0xFF17181B) else Color.White)) {
                    val current = video
                    if (current != null) key(current) { Player(current) { video = null } }
                    else Home { video = it }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing && settings().getString("Clear history on exit", "Off") == "On") history().edit().clear().apply()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.videoUri()?.let { video = it }
    }
}

@Composable fun Home(play: (Uri) -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf("Home") }
    var mode by remember { mutableStateOf(if (ctx.opt("Remember library tab") == "On") ctx.settings().getString("library_tab", ctx.opt("Default library view")) ?: ctx.opt("Default library view") else ctx.opt("Default library view")) }
    var folder by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var videos by remember { mutableStateOf(emptyList<Video>()) }
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(play) }
    LaunchedEffect(Unit) { ask.launch(permission) }
    LaunchedEffect(refresh) { videos = withContext(Dispatchers.IO) { loadVideos(ctx) } }
    val recent = remember(videos, refresh) { ctx.history().getString("recent", "")!!.replace("\\n", "\n").split("\n").mapNotNull { u -> videos.find { it.uri.toString() == u } } }
    val libraryVideos = remember(videos) { if (ctx.opt("Show hidden folders") == "On") videos else videos.filterNot { it.folder.startsWith(".") || it.name.startsWith(".") } }
    val sorted = remember(libraryVideos, tab) {
        val result = when (ctx.opt("Sort by")) {
            "Name" -> libraryVideos.sortedBy { it.name.lowercase() }
            "Duration" -> libraryVideos.sortedByDescending { it.duration }
            "Folder" -> libraryVideos.sortedBy { it.folder.lowercase() }
            else -> libraryVideos.sortedByDescending { it.added }
        }
        if (ctx.opt("Sort order") == "Ascending") result.reversed() else result
    }
    BackHandler(folder != null) { folder = null }

    Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding()) {
        key(tab) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item { Text(if (tab == "Home") "Lumina" else tab, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                when (tab) {
                    "Home" -> item { LuminaHome(videos, recent, play) { pick.launch(arrayOf("video/*")) } }
                    "Library" -> {
                        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Folders", "Videos", "Recent").forEach { m -> Chip(m, mode == m) { mode = m; if (ctx.opt("Remember library tab") == "On") ctx.settings().edit().putString("library_tab", m).apply(); folder = null } }; Chip("Refresh") { ask.launch(permission) } } }
                        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape, placeholder = { Text("Search videos") }) }
                        val inside = folder
                        if (videos.isEmpty()) item { Text("No videos found. Allow video access, then tap Refresh.", color = Muted, fontSize = 13.sp) }
                        if (mode == "Folders" && inside == null && query.isBlank()) {
                            items(libraryVideos.groupBy { it.folder }.toList()) { (name, list) -> Line(Icons.Outlined.Folder, name, "${list.size} videos") { folder = name } }
                        } else {
                            val source = if (mode == "Recent") recent else sorted
                            items(source.filter { (inside == null || it.folder == inside) && it.name.contains(query, true) }) { VideoRow(it, play) }
                        }
                    }
                    else -> item { SettingsTab { ctx.history().edit().clear().apply(); refresh++ } }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).background(Color(0xF216161B), CircleShape).border(1.dp, Color(0x14FFFFFF), CircleShape).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Home" to Icons.Outlined.Home, "Library" to Icons.Outlined.Folder, "Settings" to Icons.Outlined.Tune).forEach { (n, i) ->
                val on = tab == n
                Row(Modifier.clip(CircleShape).background(if (on) Color.White else Color.Transparent).clickable { tab = n; folder = null }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(i, n, tint = if (on) Color(0xFF0B0B0E) else Color(0xB3FFFFFF))
                    if (on) Text("  $n", color = Color(0xFF0B0B0E), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable fun VideoRow(v: Video, play: (Uri) -> Unit) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().clickable { play(v.uri) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Thumb(v.uri, Modifier.size(96.dp, 60.dp))
        Column {
            Text(if (ctx.opt("Show file extensions") == "Off") v.name.substringBeforeLast(".", v.name) else v.name, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${v.folder} · ${time(v.duration)}", fontSize = 11.sp, color = Muted)
        }
    }
}

@Composable fun Chip(t: String, on: Boolean = false, click: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(if (on) Lime else Card).clickable(onClick = click).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(t, color = if (on) Bg else Color.White, fontSize = 12.sp)
    }
}

@Composable fun Line(icon: androidx.compose.ui.graphics.vector.ImageVector, t: String, s: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(56.dp).background(Card, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Lime) }
        Column { Text(t, fontSize = 14.sp); Text(s, fontSize = 12.sp, color = Muted) }
    }
}
