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

private val Ink = Color(0xFF0B0B0E)

@Composable fun LuminaHome(videos: List<Video>, recent: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    val history = ctx.history()
    val allowed = ctx.opt("Private mode") != "On"
    val saved = history.getString("last_uri", null)?.let { u ->
        Video(Uri.parse(u), history.getString("last_title", null) ?: "Recently played", "", history.getLong("last_duration", 0L), 0L)
    }
    val hero = if (allowed) saved ?: recent.firstOrNull() else null
    val at = hero?.let { history.getLong(it.uri.toString(), 0L) } ?: 0L
    Column {
        Box(Modifier.fillMaxWidth().height(390.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF5B3B8C), Color(0xFFB04A6E), Color(0xFFC84B5A))))) {
            if (hero != null) Thumb(hero.uri, Modifier.fillMaxSize())
            val shape = RoundedCornerShape(20.dp)
            Column(Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth().background(Color(0xCC1A1A1F), shape).border(1.dp, Color(0x1AFFFFFF), shape).padding(16.dp)) {
                Text(hero?.name ?: "Pick a video", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val info = if (hero == null) "Play a video from your phone" else if (at > 0 && hero.duration > at) "${((hero.duration - at) / 60000).coerceAtLeast(1)} min left" else time(hero.duration)
                Text(info, Modifier.padding(top = 4.dp), color = Color(0xFFA0A0A8), fontSize = 13.sp)
                Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(50.dp).clip(CircleShape).background(Color.White).clickable { if (hero != null) play(hero.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp), Ink)
                    Spacer(Modifier.width(8.dp))
                    Text(if (at > 0) "Resume" else "Play", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        val items = recent.filter { it.uri != hero?.uri }.take(10)
        if (allowed && ctx.opt("Continue watching") == "On" && items.isNotEmpty()) {
            Text("Continue watching", Modifier.padding(top = 24.dp, bottom = 14.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items.forEach { v ->
                    Box(Modifier.size(155.dp, 94.dp).clip(RoundedCornerShape(16.dp)).clickable { play(v.uri) }) {
                        Thumb(v.uri, Modifier.fillMaxSize())
                        Text(time(v.duration), Modifier.align(Alignment.BottomEnd).padding(6.dp).background(Color(0xB3000000), CircleShape).padding(horizontal = 6.dp), color = Color.White, fontSize = 10.sp)
                        val part = history.getLong(v.uri.toString(), 0L).toFloat() / v.duration.coerceAtLeast(1)
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(part.coerceIn(0f, 1f)).height(2.dp).background(Lime))
                    }
                }
            }
        }
        Row(Modifier.padding(top = 24.dp).fillMaxWidth().clickable { pick() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).background(Card, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.VideoFile, null, tint = Lime) }
            Column {
                Text("Open a file", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Play a video from your phone", fontSize = 13.sp, color = Color(0xFF8E8E93))
            }
        }
    }
}
