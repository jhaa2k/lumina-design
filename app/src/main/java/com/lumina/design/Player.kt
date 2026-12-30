package com.lumina.design

import android.app.Activity
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

private val Dark = Color(0xAD19191C)
private val Purple = Color(0xFF8B5CF6)
private fun time(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
}

@Composable fun Player(uri: Uri, gestures: Boolean, close: () -> Unit) {
    val ctx = LocalContext.current
    val activity = ctx as Activity
    val audio = remember { ctx.getSystemService(AudioManager::class.java) }
    val exo = remember { ExoPlayer.Builder(ctx).build().apply { setMediaItem(MediaItem.fromUri(uri)); prepare(); play() } }
    var pos by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(true) }
    var controls by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var hud by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            exo.release()
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity.window.attributes = activity.window.attributes.apply { screenBrightness = -1f }
        }
    }
    LaunchedEffect(Unit) { while (true) { pos = exo.currentPosition; playing = exo.playWhenReady; delay(300) } }
    LaunchedEffect(hud) { if (hud != null) { delay(900); hud = null } }
    BackHandler { if (!locked) close() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView({ PlayerView(it).apply { useController = false; player = exo } }, Modifier.fillMaxSize(),
            update = { it.resizeMode = if (zoom) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT })
        Box(Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { controls = !controls }) }
            .pointerInput(gestures, locked) {
                if (!gestures || locked) return@pointerInput
                var left = false
                var level = 0f
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                detectVerticalDragGestures(onDragStart = {
                    left = it.x < size.width / 2
                    controls = false
                    level = if (left) activity.window.attributes.screenBrightness.takeIf { b -> b >= 0 } ?: .5f
                    else audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
                }) { _, dy ->
                    level = (level - dy / size.height).coerceIn(0f, 1f)
                    if (left) activity.window.attributes = activity.window.attributes.apply { screenBrightness = level }
                    else audio.setStreamVolume(AudioManager.STREAM_MUSIC, (level * max).toInt(), 0)
                    hud = "${if (left) "Brightness" else "Volume"} ${(level * 100).toInt()}%"
                }
            })
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (locked) {
                Round(Icons.Outlined.Lock, "Unlock", Modifier.align(Alignment.TopEnd).padding(24.dp)) { locked = false; controls = true }
            } else if (controls) {
                Text(uri.lastPathSegment?.substringAfterLast('/') ?: "Video", fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp).fillMaxWidth(.6f))
                Row(Modifier.align(Alignment.TopEnd).padding(horizontal = 24.dp, vertical = 28.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Round(Icons.Outlined.Lock, "Lock") { locked = true }
                    Round(Icons.Outlined.ArrowBack, "Back", click = close)
                }
                Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(80.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ exo.seekTo(pos - 10000) }) { Icon(Icons.Outlined.Replay10, "Back 10 seconds", Modifier.size(40.dp), Color.White) }
                    IconButton({ if (playing) exo.pause() else exo.play(); playing = !playing }, Modifier.size(64.dp)) {
                        Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Play or pause", Modifier.size(60.dp), Color.White)
                    }
                    IconButton({ exo.seekTo(pos + 10000) }) { Icon(Icons.Outlined.Forward10, "Forward 10 seconds", Modifier.size(40.dp), Color.White) }
                }
                Column(Modifier.align(Alignment.BottomCenter).padding(start = 26.dp, end = 26.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val total = exo.duration.coerceAtLeast(1)
                    Slider(pos.toFloat() / total, { pos = (it * total).toLong(); exo.seekTo(pos) },
                        colors = SliderDefaults.colors(thumbColor = Purple, activeTrackColor = Purple, inactiveTrackColor = Color(0xFF4A4458)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(time(pos), time(exo.duration)).forEach { Text(it, fontSize = 12.sp, modifier = Modifier.background(Dark, CircleShape).padding(horizontal = 12.dp, vertical = 2.dp)) }
                    }
                    Row(Modifier.background(Dark, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp)) {
                        Dock(Icons.Outlined.Fullscreen, "Zoom") { zoom = !zoom }
                        Dock(Icons.Outlined.Speed, "${speed}x") { speed = if (speed >= 2f) .5f else speed + .25f; exo.setPlaybackSpeed(speed) }
                        Dock(Icons.Outlined.ClosedCaption, "Subs") {}
                        Dock(Icons.Outlined.Speaker, "Audio") {}
                    }
                }
            }
            val label = hud
            if (label != null) {
                Row(Modifier.align(Alignment.TopCenter).padding(top = 34.dp).background(Color(0xE0282828), CircleShape).padding(start = 8.dp, top = 8.dp, end = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).background(Color(0x1AFFFFFF), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(if (label.startsWith("V")) Icons.Outlined.VolumeUp else Icons.Outlined.BrightnessMedium, null, Modifier.size(18.dp), Color.White)
                    }
                    Text("  $label", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable private fun Round(i: ImageVector, label: String, m: Modifier = Modifier, click: () -> Unit) {
    IconButton(click, m.size(44.dp).background(Dark, CircleShape)) { Icon(i, label, tint = Color.White) }
}

@Composable private fun Dock(i: ImageVector, t: String, click: () -> Unit) {
    Row(Modifier.clip(CircleShape).clickable(onClick = click).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(i, null, tint = Color.White)
        Text("  $t", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
