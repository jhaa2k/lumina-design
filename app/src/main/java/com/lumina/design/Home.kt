package com.lumina.design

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

val Ink = Color(0xFF0B0B0E)

@Composable fun LuminaHome(videos: List<Video>, play: (Uri) -> Unit, pick: () -> Unit, changed: () -> Unit, allow: () -> Unit) {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    // The player saves as it closes, so read history again after the first frame.
    LaunchedEffect(Unit) {
        val last = ctx.history().getString("last_speed", null)
        if (last != null && ctx.opt("Remember playback speed") == "On") ctx.settings().edit().putString("Default speed", last).apply()
        version++
    }
    key(version) { HomeContent(videos, play, pick, changed, allow) }
}

@Composable private fun HomeContent(videos: List<Video>, play: (Uri) -> Unit, pick: () -> Unit, changed: () -> Unit, allow: () -> Unit) {
    val ctx = LocalContext.current
    val history = ctx.history()
    val allowed = ctx.opt("Private mode") != "On"
    fun position(v: Video) = history.getLong(v.uri.toString(), 0L)
    val recent = if (allowed) history.getString("recent", "").orEmpty().split("\n").mapNotNull { u -> videos.find { it.uri.toString() == u } } else emptyList()
    val saved = history.getString("last_uri", null)?.takeIf { allowed && it !in ctx.hidden() }?.let { u ->
        videos.find { it.uri.toString() == u }
            ?: if (u.startsWith("content://media/")) null else Video(Uri.parse(u), history.getString("last_title", null) ?: "Recently played", "", history.getLong("last_duration", 0L), 0L)
    }
    // Unfinished videos come first, then the last one played, then the newest on the phone.
    val hero = saved?.takeIf { position(it) > 0 } ?: recent.firstOrNull { position(it) > 0 } ?: saved ?: recent.firstOrNull() ?: videos.firstOrNull()
    val at = if (hero != null && allowed) position(hero) else 0L
    val played = hero != null && (hero.uri == saved?.uri || recent.any { it.uri == hero.uri })
    var size by remember { mutableStateOf(ctx.settings().getString("thumb_size", "M") ?: "M") }

    Column {
        Box(Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Lime.copy(alpha = .45f), Card)))) {
            if (hero != null) Thumb(hero.uri, Modifier.fillMaxSize().clickable { play(hero.uri) }, at)
            val shape = RoundedCornerShape(20.dp)
            Column(Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().background(Color(0xD91A1A1F), shape).border(1.dp, Color(0x1AFFFFFF), shape).padding(14.dp)) {
                Text(if (hero == null) "Start watching" else if (at > 0) "Continue watching" else if (played) "Last played" else "Suggested for you", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(hero?.name ?: "Pick a video", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (hero != null) Text(if (at > 0 && hero.duration > at) "${time(at)} watched · ${time(hero.duration - at)} left" else time(hero.duration), color = Color(0xFFA0A0A8), fontSize = 12.sp)
                if (hero != null && at > 0 && hero.duration > 0) LinearProgressIndicator({ (at.toFloat() / hero.duration).coerceIn(0f, 1f) }, Modifier.padding(top = 8.dp).fillMaxWidth().height(3.dp), color = Lime, trackColor = Color(0x33FFFFFF))
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(CircleShape).background(Lime).clickable { if (hero != null) play(hero.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(20.dp), Ink)
                    Spacer(Modifier.width(8.dp))
                    Text(if (at > 0) "Resume" else "Play", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        val unfinished = recent.filter { position(it) > 0 && it.uri != hero?.uri }.take(10)
        val rows = listOf("Continue watching" to if (ctx.opt("Continue watching") == "On") unfinished else emptyList(), "On your device" to videos.take(15))
        rows.filter { it.second.isNotEmpty() }.forEach { (title, list) ->
            Row(Modifier.padding(top = 20.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (title == "On your device") listOf("S", "M", "L").forEach { s -> Chip(s, size == s) { size = s; ctx.settings().edit().putString("thumb_size", s).apply() } }
            }
            val width = when (size) { "S" -> 120.dp; "L" -> 220.dp; else -> 160.dp }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                list.forEach { v -> VideoCard(v, Modifier.width(width), width * 0.6f, play, changed) }
            }
        }
        if (videos.isEmpty()) Box(Modifier.padding(top = 20.dp)) { Line(Icons.Outlined.VideoLibrary, "Allow video access", "Show the videos on your phone here", allow) }
        Box(Modifier.padding(top = 20.dp)) { Line(Icons.Outlined.VideoFile, "Open a file", "Play a video from your phone", pick) }
    }
}
