package com.lumina.design

import android.Manifest
import android.content.Context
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

val Bg = Color(0xFF0B0B10)
val Card = Color(0xFF1C1C26)
val Lilac = Color(0xFFB9A8FF)
val Glass = Color(0xE620202A)
val Muted = Color(0xFFA5A5B4)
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
        if (b == null) video = intent.videoUri()
        setContent {
            MaterialTheme(darkColorScheme(primary = Lilac)) {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = Poppins, color = Color.White)) {
                    val current = video
                    val prefs = getSharedPreferences("lumina", Context.MODE_PRIVATE)
                    if (current != null) key(current) { Player(current, prefs.getBoolean("gestures", true)) { video = null } }
                    else Home { video = it }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.videoUri()?.let { video = it }
    }
}

@Composable fun Home(play: (Uri) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("lumina", Context.MODE_PRIVATE) }
    var tab by remember { mutableStateOf("Home") }
    var mode by remember { mutableStateOf("Folders") }
    var folder by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var gestures by remember { mutableStateOf(prefs.getBoolean("gestures", true)) }
    var refresh by remember { mutableIntStateOf(0) }
    var videos by remember { mutableStateOf(emptyList<Video>()) }
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(play) }
    LaunchedEffect(Unit) { ask.launch(permission) }
    LaunchedEffect(refresh) { videos = withContext(Dispatchers.IO) { loadVideos(ctx) } }
    val recent = remember(videos) { prefs.getString("recent", "")!!.split("\n").mapNotNull { u -> videos.find { it.uri.toString() == u } } }
    BackHandler(folder != null) { folder = null }

    Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(if (tab == "Home") "Lumina" else tab, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
            when (tab) {
                "Home" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("Open file", true) { pick.launch(arrayOf("video/*")) }
                            Chip("Refresh") { ask.launch(permission) }
                        }
                    }
                    if (recent.isNotEmpty()) item { Text("Continue watching", fontWeight = FontWeight.SemiBold) }
                    items(recent.take(3)) { VideoRow(it, play) }
                    item { Text("Recently added", fontWeight = FontWeight.SemiBold) }
                    if (videos.isEmpty()) item { Text("No videos found. Allow video access, then tap Refresh.", color = Muted, fontSize = 13.sp) }
                    items(videos.take(10)) { VideoRow(it, play) }
                }
                "Library" -> {
                    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Folders", "Videos", "Recent").forEach { m -> Chip(m, mode == m) { mode = m; folder = null } } } }
                    item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search videos") }) }
                    val inside = folder
                    if (mode == "Folders" && inside == null && query.isBlank()) {
                        items(videos.groupBy { it.folder }.toList()) { (name, list) ->
                            Line(Icons.Outlined.Folder, name, "${list.size} videos") { folder = name }
                        }
                    } else {
                        val source = if (mode == "Recent") recent else videos
                        items(source.filter { (inside == null || it.folder == inside) && it.name.contains(query, true) }) { VideoRow(it, play) }
                    }
                }
                else -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("Swipe gestures"); Text("Seek, volume and brightness", fontSize = 12.sp, color = Muted) }
                            Switch(gestures, { gestures = it; prefs.edit().putBoolean("gestures", it).apply() })
                        }
                    }
                    item { Line(Icons.Outlined.History, "Clear history", "Recent list and resume points") { prefs.edit().clear().putBoolean("gestures", gestures).apply(); refresh++; videos = emptyList() } }
                }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).background(Glass, CircleShape).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Home" to Icons.Outlined.Home, "Library" to Icons.Outlined.Folder, "Settings" to Icons.Outlined.Tune).forEach { (n, i) ->
                val on = tab == n
                Row(Modifier.clip(CircleShape).background(if (on) Color.White else Color.Transparent).clickable { tab = n; folder = null }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(i, n, tint = if (on) Bg else Color.White)
                    if (on) Text("  $n", color = Bg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable fun VideoRow(v: Video, play: (Uri) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { play(v.uri) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Thumb(v.uri, Modifier.size(96.dp, 60.dp))
        Column {
            Text(v.name, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${v.folder} · ${time(v.duration)}", fontSize = 11.sp, color = Muted)
        }
    }
}

@Composable fun Chip(t: String, on: Boolean = false, click: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(if (on) Color.White else Card).clickable(onClick = click).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(t, color = if (on) Bg else Color.White, fontSize = 12.sp)
    }
}

@Composable fun Line(icon: androidx.compose.ui.graphics.vector.ImageVector, t: String, s: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(52.dp).background(Card, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Lilac) }
        Column { Text(t, fontSize = 14.sp); Text(s, fontSize = 12.sp, color = Muted) }
    }
}
