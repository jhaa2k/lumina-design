package com.lumina.design

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

val Bg = Color(0xFF0B0B10)
val Card = Color(0xFF1C1C26)
val Lilac = Color(0xFFB9A8FF)
val Glass = Color(0xD120202A)
val Muted = Color(0xFFA5A5B4)
val Poppins = FontFamily(Font(R.font.poppins_regular), Font(R.font.poppins_semibold, FontWeight.SemiBold), Font(R.font.poppins_bold, FontWeight.Bold))

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContent { MaterialTheme(darkColorScheme()) { CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = Poppins, color = Color.White)) { App() } } }
    }
}

@Composable fun App() {
    var tab by remember { mutableStateOf("Home") }
    var video by remember { mutableStateOf<Uri?>(null) }
    var link by remember { mutableStateOf<String?>(null) }
    var gestures by remember { mutableStateOf(true) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { video = it }
    val open: () -> Unit = { pick.launch(arrayOf("video/*")) }
    val current = video
    if (current != null) {
        Player(current, gestures) { video = null }
    } else {
        Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, top = 32.dp, end = 20.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (tab == "Home") "Lumina" else tab, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                when (tab) {
                    "Home" -> {
                        Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF4B3B8F), Color(0xFFC0566B), Color(0xFF1A1220))))) {
                            Column(Modifier.align(Alignment.BottomCenter).padding(14.dp).background(Glass, RoundedCornerShape(22.dp)).padding(14.dp)) {
                                Text("Open a video", fontWeight = FontWeight.SemiBold)
                                Text("From your phone", fontSize = 12.sp, color = Muted)
                                Spacer(Modifier.height(10.dp))
                                Chip("Play", true, Modifier.fillMaxWidth(), open)
                            }
                        }
                        Text("Continue watching", fontWeight = FontWeight.SemiBold)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(Color(0xFF24566B), Color(0xFF6B4A24), Color(0xFF3D2A5C)).forEach { Box(Modifier.size(170.dp, 100.dp).background(it, RoundedCornerShape(18.dp))) }
                        }
                        Line(Icons.Outlined.Link, "Play from link", "Paste a video URL to stream") { link = "" }
                    }
                    "Library" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Folders", true); Chip("Videos"); Chip("Recent") }
                        listOf("Camera", "Downloads", "Movies", "WhatsApp", "Screen recordings").forEach { Line(Icons.Outlined.Folder, it, "Browse videos", open) }
                    }
                    else -> {
                        Text("Appearance", fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Dark", true); Chip("Light"); Chip("System") }
                        Text("Playback", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("Swipe gestures"); Text("Volume and brightness", fontSize = 12.sp, color = Muted) }
                            Switch(gestures, { gestures = it })
                        }
                        Line(Icons.Outlined.Language, "App language", "English") {}
                        Line(Icons.Outlined.ClosedCaption, "Subtitle style", "Size, color, background") {}
                    }
                }
            }
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).background(Glass, CircleShape).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Home" to Icons.Outlined.Home, "Library" to Icons.Outlined.Folder, "Settings" to Icons.Outlined.Tune).forEach { (n, i) ->
                    val on = tab == n
                    Row(Modifier.clip(CircleShape).background(if (on) Color.White else Color.Transparent).clickable { tab = n }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(i, n, tint = if (on) Bg else Color.White)
                        if (on) Text("  $n", color = Bg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    val url = link
    if (url != null) {
        AlertDialog(
            onDismissRequest = { link = null },
            confirmButton = { TextButton({ if (url.startsWith("http")) { video = Uri.parse(url); link = null } }) { Text("Play") } },
            title = { Text("Play from link") },
            text = { OutlinedTextField(url, { link = it }, singleLine = true) },
        )
    }
}

@Composable fun Chip(t: String, on: Boolean = false, m: Modifier = Modifier, click: () -> Unit = {}) {
    Box(m.clip(CircleShape).background(if (on) Color.White else Card).clickable(onClick = click).padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(t, color = if (on) Bg else Color.White, fontSize = 12.sp)
    }
}

@Composable fun Line(icon: ImageVector, t: String, s: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(56.dp).background(Card, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Lilac) }
        Column { Text(t, fontSize = 14.sp); Text(s, fontSize = 12.sp, color = Muted) }
    }
}
