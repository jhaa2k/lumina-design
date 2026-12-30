package com.lumina.design

import android.content.Context
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

class Opt(val section: String, val title: String, val values: List<String>)
private val onOff = listOf("On", "Off")
private val offOn = listOf("Off", "On")
val Options = listOf(
    Opt("General", "Keep screen on", onOff), Opt("General", "Orientation", listOf("Landscape", "Portrait", "Auto")), Opt("General", "Private mode", offOn),
    Opt("Playback", "Resume playback", onOff), Opt("Playback", "Default speed", listOf("1.0", "1.25", "1.5", "2.0", "0.5", "0.75")), Opt("Playback", "Seek step (seconds)", listOf("10", "15", "30", "5")), Opt("Playback", "Loop by default", offOn),
    Opt("Video", "Aspect ratio", listOf("Fit", "Crop", "Stretch")),
    Opt("Gestures", "Swipe to seek", onOff), Opt("Gestures", "Brightness swipe", onOff), Opt("Gestures", "Volume swipe", onOff), Opt("Gestures", "Double-tap seek", onOff), Opt("Gestures", "Long-press speed", listOf("2.0", "3.0", "1.5", "Off")),
    Opt("Controls", "Auto-hide delay (seconds)", listOf("3", "5", "10", "2")),
    Opt("Library", "Sort by", listOf("Date", "Name", "Duration")),
)

fun Context.settings() = getSharedPreferences("settings", Context.MODE_PRIVATE)
fun Context.history() = getSharedPreferences("lumina", Context.MODE_PRIVATE)
fun Context.opt(title: String): String = settings().getString(title, null) ?: Options.first { it.title == title }.values[0]

@Composable fun HomeTab(videos: List<Video>, recent: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    val hero = recent.firstOrNull() ?: videos.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF4B3B8F), Color(0xFFC0566B), Color(0xFF1A1220))))) {
            if (hero != null) Thumb(hero.uri, Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().background(Glass, RoundedCornerShape(22.dp)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(22.dp)).padding(15.dp)) {
                Text(hero?.name ?: "Pick a video", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val at = hero?.let { ctx.history().getLong(it.uri.toString(), 0L) } ?: 0L
                Text(if (hero == null) "From your phone" else if (at > 0) "${((hero.duration - at) / 60000).coerceAtLeast(1)} min left" else time(hero.duration), fontSize = 12.sp, color = Color(0xFFC9C9D4))
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(44.dp).clip(CircleShape).background(Lime).clickable { if (hero != null) play(hero.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PlayArrow, null, tint = Bg)
                    Text(if (at > 0) "  Resume" else "  Play", color = Bg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (recent.isNotEmpty()) {
            Text("Continue watching", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                recent.take(10).forEach { v ->
                    Box(Modifier.size(170.dp, 100.dp).clip(RoundedCornerShape(18.dp)).clickable { play(v.uri) }) {
                        Thumb(v.uri, Modifier.fillMaxSize())
                        val part = ctx.history().getLong(v.uri.toString(), 0L).toFloat() / v.duration.coerceAtLeast(1)
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(part.coerceIn(0f, 1f)).height(3.dp).background(Lime))
                    }
                }
            }
        }
        Line(Icons.Outlined.VideoFile, "Open a file", "Play any video on your phone", pick)
    }
}

@Composable fun SettingsTab(onClear: () -> Unit) {
    val ctx = LocalContext.current
    var search by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape, placeholder = { Text("Search settings") })
        key(version) {
            Options.filter { it.title.contains(search, true) || it.section.contains(search, true) }.groupBy { it.section }.forEach { (section, list) ->
                Text(section, Modifier.padding(top = 10.dp), color = Lime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Card)) {
                    list.forEach { o ->
                        key(o.title) {
                            var value by remember { mutableStateOf(ctx.opt(o.title)) }
                            val next = {
                                value = o.values[(o.values.indexOf(value) + 1) % o.values.size]
                                ctx.settings().edit().putString(o.title, value).apply()
                            }
                            Row(Modifier.fillMaxWidth().clickable { next() }.heightIn(min = 54.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(o.title, Modifier.weight(1f), fontSize = 13.sp)
                                if ("On" in o.values) Switch(value == "On", { next() })
                                else Text(value, color = Lime, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        Line(Icons.Outlined.History, "Clear history", "Recent list and resume points", onClear)
        Line(Icons.Outlined.RestartAlt, "Reset settings", "Back to defaults") { ctx.settings().edit().clear().apply(); version++ }
        Line(Icons.Outlined.Info, "Lumina 1.2", "Offline. No ads, no tracking.") {}
    }
}
