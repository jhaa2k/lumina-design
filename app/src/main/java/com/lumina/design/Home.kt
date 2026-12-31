package com.lumina.design

import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val Ink = Color(0xFF0B0B0E)

@Composable fun LuminaHome(videos: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    val history = ctx.history()
    val enabled = ctx.opt("Private mode") != "On" && ctx.opt("Resume playback") == "On"
    val savedUri = history.getString("last_uri", null)?.let(Uri::parse)
    val savedThumbnailUri = history.getString("last_thumbnail_uri", savedUri?.toString())?.let(Uri::parse)
    val savedPosition = savedUri?.let {
        maxOf(history.getLong("last_position", 0L), history.getLong(it.toString(), 0L))
    } ?: 0L
    val savedDuration = history.getLong("last_duration", 0L)
    val savedTitle = history.getString("last_title", null) ?: "Recently played"
    val sourceAvailable by produceState<Boolean?>(null, enabled, savedUri) {
        value = if (!enabled || savedUri == null) {
            false
        } else {
            withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openFileDescriptor(savedUri, "r")?.use { true } ?: false
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    android.util.Log.w("Lumina", "Saved resume video is no longer accessible.", error)
                    false
                }
            }
        }
    }
    val savedVideo = if (enabled) savedUri?.let { uri ->
        videos.find { it.uri == uri } ?: Video(uri, savedTitle, "Recently played", savedDuration, 0L)
    }?.takeIf { savedPosition > 0L && (savedDuration <= 0L || savedPosition < savedDuration - 2000L) } else null
    val incomplete = if (enabled) history.getString("recent", "").orEmpty().split("\n")
        .filter { it.isNotBlank() }.mapNotNull { raw ->
            val uri = Uri.parse(raw)
            val v = videos.find { it.uri == uri }
                ?: if (uri == savedUri) Video(uri, savedTitle, "Recently played", savedDuration, 0L) else null
            val pos = history.getLong(raw, 0L)
            v?.takeIf {
                it.uri != savedUri && pos > 0L && (it.duration <= 0L || pos < it.duration - 2000L)
            }
        }.distinctBy { it.uri } else emptyList()
    val hero = savedVideo ?: incomplete.firstOrNull()
    // Home always prioritizes playback history. Never substitute an unrelated suggested video.
    val lastPlayed = if (ctx.opt("Private mode") != "On") {
        savedUri?.let { uri -> videos.find { it.uri == uri } ?: Video(uri, savedTitle, "Recently played", savedDuration, 0L) }
            ?: history.getString("recent", "").orEmpty().split("\n").firstOrNull { it.isNotBlank() }?.let { raw ->
                val uri = Uri.parse(raw)
                videos.find { it.uri == uri }
            }
    } else null
    val card = hero ?: lastPlayed
    val position = hero?.let {
        if (it.uri == savedUri) savedPosition else history.getLong(it.uri.toString(), 0L)
    } ?: 0L
    val remaining = (hero?.duration ?: 0L) - position
    val thumbnailWidth = when (ctx.opt("Home thumbnail size")) { "Compact" -> 132.dp; "Large" -> 190.dp; else -> 158.dp }
    Column(Modifier.animateContentSize(tween(260)), verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Box(Modifier.fillMaxWidth().height(300.dp).animateContentSize(tween(280)).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Lime.copy(alpha = .28f), Card, Color(0xFF15151A))))) {
                if (card != null) {
                    Thumb(
                        if (card.uri == savedUri) savedThumbnailUri ?: card.uri else card.uri,
                        Modifier.fillMaxSize(),
                        position
                    )
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                } else {
                    // Kept at the top so it never sits behind the text.
                    Icon(Icons.Outlined.Movie, null, Modifier.align(Alignment.TopCenter).padding(top = 36.dp).size(64.dp), tint = Lime.copy(alpha = .65f))
                }
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp)) {
                    Text(if (hero != null) "CONTINUE WATCHING" else if (card != null) "LAST PLAYED" else "YOUR VIDEO LIBRARY", color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(card?.name ?: "Ready when you are", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (card == null) "Choose a video from your device to start watching"
                        else if (hero == null) "${time(card.duration)} · ${card.folder}"
                        else if (remaining > 0L) "${time(position)} watched · ${time(remaining)} left"
                        else "Continue from where you stopped",
                        color = Color(0xFFD0D0D5), fontSize = 11.sp
                    )
                    if (enabled && savedUri != null && sourceAvailable == false) {
                        Text("File access expired. Choose this video again to restore access.", color = Color(0xFFD0D0D5), fontSize = 11.sp)
                    }
                    if (hero != null && hero.duration > 0L) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator({ (position.toFloat() / hero.duration).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), color = Lime, trackColor = Color.White.copy(alpha = .25f))
                    }
                    Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(48.dp).clip(CircleShape).background(Lime).clickable { if (card != null) play(card.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PlayArrow, null, Modifier.size(20.dp), Ink)
                        Spacer(Modifier.width(7.dp))
                        Text(if (hero != null) "Resume" else if (card != null) "Play again" else "Pick a video", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (enabled && incomplete.isNotEmpty() && ctx.opt("Continue watching") == "On") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Continue watching", Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${incomplete.size} videos", color = Muted, fontSize = 11.sp)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    incomplete.take(12).forEach { v ->
                        val at = history.getLong(v.uri.toString(), 0L)
                        Column(Modifier.width(thumbnailWidth).animateContentSize(tween(220)).clickable { play(v.uri) }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth().height(thumbnailWidth * .58f).clip(RoundedCornerShape(14.dp))) {
                                Thumb(v.uri, Modifier.fillMaxSize(), at)
                                Text(time(v.duration), Modifier.align(Alignment.BottomEnd).padding(6.dp).background(Color(0xC9000000), CircleShape).padding(horizontal = 6.dp, vertical = 3.dp), color = Color.White, fontSize = 9.sp)
                                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth((at.toFloat() / v.duration.coerceAtLeast(1L)).coerceIn(0f, 1f)).height(3.dp).background(Lime))
                            }
                            Text(v.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${time(at)} watched", color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }

            if (videos.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("On your device", Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${videos.size} videos", color = Muted, fontSize = 11.sp)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    videos.take(16).forEach { v ->
                        Column(Modifier.width(thumbnailWidth).animateContentSize(tween(220)).clickable { play(v.uri) }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth().height(thumbnailWidth * .58f).clip(RoundedCornerShape(14.dp))) {
                                Thumb(v.uri, Modifier.fillMaxSize())
                                Text(time(v.duration), Modifier.align(Alignment.BottomEnd).padding(6.dp).background(Color(0xC9000000), CircleShape).padding(horizontal = 6.dp, vertical = 3.dp), color = Color.White, fontSize = 9.sp)
                            }
                            Text(v.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(v.folder, color = Muted, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).clickable { pick() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Lime.copy(alpha = .12f)), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.FolderOpen, null, tint = Lime) }
                Column(Modifier.weight(1f)) {
                    Text("Pick a file", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Browse videos from any folder", fontSize = 11.sp, color = Muted)
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
            }
        }
}
