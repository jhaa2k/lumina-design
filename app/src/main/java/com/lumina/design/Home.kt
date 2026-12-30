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

@Composable fun LuminaHome(videos: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    // The player saves as it closes, so read history again after the first frame.
    LaunchedEffect(Unit) {
        val last = ctx.history().getString("last_speed", null)
        if (last != null && ctx.opt("Remember playback speed") == "On") ctx.settings().edit().putString("Default speed", last).apply()
        version++
    }
    key(version) { HomeContent(videos, play, pick) }
}

@Composable private fun HomeContent(videos: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    val history = ctx.history()
    val allowed = ctx.opt("Private mode") != "On"
    val recent = history.getString("recent", "").orEmpty().split("\n").mapNotNull { u -> videos.find { it.uri.toString() == u } }
    val saved = history.getString("last_uri", null)?.let { u ->
        Video(Uri.parse(u), history.getString("last_title", null) ?: "Recently played", "", history.getLong("last_duration", 0L), 0L)
    }
    val hero = if (allowed) saved ?: recent.firstOrNull() else null
    val at = hero?.let { history.getLong(it.uri.toString(), 0L) } ?: 0L
    Column {
        Box(Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Lime.copy(alpha = .45f), Card)))) {
            if (hero != null) Thumb(hero.uri, Modifier.fillMaxSize(), at)
            val shape = RoundedCornerShape(20.dp)
            Column(Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth().background(Color(0xD91A1A1F), shape).border(1.dp, Color(0x1AFFFFFF), shape).padding(16.dp)) {
                Text(if (hero == null) "Start watching" else if (at > 0) "Continue watching" else "Last played", color = Lime, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(hero?.name ?: "Pick a video", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val info = if (hero == null) "Play a video from your phone" else if (at > 0 && hero.duration > at) "${time(at)} watched · ${((hero.duration - at) / 60000).coerceAtLeast(1)} min left" else time(hero.duration)
                Text(info, color = Color(0xFFA0A0A8), fontSize = 12.sp)
                if (at > 0 && hero != null && hero.duration > 0) LinearProgressIndicator({ (at.toFloat() / hero.duration).coerceIn(0f, 1f) }, Modifier.padding(top = 10.dp).fillMaxWidth().height(3.dp), color = Lime, trackColor = Color(0x33FFFFFF))
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(50.dp).clip(CircleShape).background(Lime).clickable { if (hero != null) play(hero.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(20.dp), Ink)
                    Spacer(Modifier.width(8.dp))
                    Text(if (at > 0) "Resume" else "Play", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        val items = recent.filter { it.uri != hero?.uri }.take(10)
        if (allowed && ctx.opt("Continue watching") == "On" && items.isNotEmpty()) {
            Text("Recently played", Modifier.padding(top = 24.dp, bottom = 14.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items.forEach { v ->
                    Box(Modifier.size(155.dp, 94.dp).clip(RoundedCornerShape(16.dp)).clickable { play(v.uri) }) {
                        Thumb(v.uri, Modifier.fillMaxSize())
                        Text(time(v.duration), Modifier.align(Alignment.BottomEnd).padding(6.dp).background(Color(0xB3000000), CircleShape).padding(horizontal = 6.dp), color = Color.White, fontSize = 10.sp)
                        val part = history.getLong(v.uri.toString(), 0L).toFloat() / v.duration.coerceAtLeast(1)
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(part.coerceIn(0f, 1f)).height(3.dp).background(Lime))
                    }
                }
            }
        }
        Box(Modifier.padding(top = 24.dp)) { Line(Icons.Outlined.VideoFile, "Open a file", "Play a video from your phone", pick) }
    }
}
