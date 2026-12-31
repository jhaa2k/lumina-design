package com.lumina.design

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.*
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

private fun findPlayerView(view: View): PlayerView? {
    if (view is PlayerView) return view
    if (view is ViewGroup) for (i in 0 until view.childCount) findPlayerView(view.getChildAt(i))?.let { return it }
    return null
}

private fun toast(ctx: Context, text: String) = Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()

private fun screenshot(ctx: Context, view: PlayerView) {
    val surface = view.videoSurfaceView as? SurfaceView
    val size = view.player?.videoSize
    if (Build.VERSION.SDK_INT < 29 || surface == null || size == null || size.width <= 0 || size.height <= 0) {
        toast(ctx, "Screenshot is not available for this video or phone")
        return
    }
    val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
    runCatching {
        PixelCopy.request(surface, bitmap, { result ->
            val saved = result == PixelCopy.SUCCESS && runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "Lumina_${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Lumina")
                }
                val target = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
                ctx.contentResolver.openOutputStream(target)!!.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }.getOrDefault(false)
            toast(ctx, if (saved) "Saved to Pictures/Lumina" else "Could not save the screenshot")
        }, Handler(Looper.getMainLooper()))
    }.onFailure { toast(ctx, "Could not take a screenshot") }
}

/** Adds pinch zoom and a More menu (two-finger tap) around the player. */
@Composable fun PlayerExtras(uri: Uri, open: (Uri) -> Unit, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val root = LocalView.current
    var view by remember { mutableStateOf<PlayerView?>(null) }
    var folder by remember { mutableStateOf(emptyList<Video>()) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var menu by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    var pointA by remember { mutableStateOf<Long?>(null) }
    var pointB by remember { mutableStateOf<Long?>(null) }
    var autoplay by remember { mutableStateOf(ctx.settings().getBoolean("autoplay_next", true)) }
    val index = folder.indexOfFirst { it.uri == uri }
    val previous = if (index > 0) folder[index - 1] else null
    val next = if (index >= 0) folder.getOrNull(index + 1) else null

    LaunchedEffect(Unit) {
        while (view?.player == null) { view = findPlayerView(root.rootView); delay(100) }
    }
    LaunchedEffect(uri) {
        folder = withContext(Dispatchers.IO) {
            val all = loadVideos(ctx)
            val current = all.find { it.uri == uri }
            if (current == null) emptyList() else all.filter { it.folder == current.folder }.sortedBy { it.name.lowercase() }
        }
    }
    DisposableEffect(view, next, autoplay) {
        val player = view?.player
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && autoplay && next != null) open(next.uri)
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
    LaunchedEffect(view, zoom) { view?.videoSurfaceView?.apply { scaleX = zoom; scaleY = zoom } }
    LaunchedEffect(pointA, pointB) {
        val a = pointA
        val b = pointB
        while (a != null && b != null) {
            view?.player?.let { if (it.currentPosition >= b) it.seekTo(a) }
            delay(100)
        }
    }

    Box(Modifier.fillMaxSize().pointerInput(Unit) {
        awaitEachGesture {
            var two = false
            var zoomed = false
            var start = 0L
            var end = 0L
            var total = 1f
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                end = event.changes.first().uptimeMillis
                if (event.changes.count { it.pressed } >= 2) {
                    if (!two) { two = true; start = end }
                    val step = event.calculateZoom()
                    total *= step
                    if (abs(total - 1f) > 0.06f) zoomed = true
                    if (zoomed) zoom = (zoom * step).coerceIn(1f, 4f)
                }
                if (two) event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
            if (two && !zoomed && end - start < 400) menu = true
        }
    }) { content() }

    if (menu) AlertDialog(
        onDismissRequest = { menu = false },
        title = { Text("More") },
        confirmButton = { TextButton({ menu = false }) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                @Composable fun item(label: String, enabled: Boolean = true, action: () -> Unit) =
                    Text(label, Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = action).padding(vertical = 14.dp), color = if (enabled) LocalContentColor.current else Muted)
                item("Next video", next != null) { menu = false; next?.let { open(it.uri) } }
                item("Previous video", previous != null) { menu = false; previous?.let { open(it.uri) } }
                item(if (autoplay) "Autoplay next: On" else "Autoplay next: Off") {
                    autoplay = !autoplay
                    ctx.settings().edit().putBoolean("autoplay_next", autoplay).apply()
                }
                item(if (pointA == null) "A-B repeat: set A" else if (pointB == null) "A-B repeat: set B (A at ${time(pointA ?: 0L)})" else "A-B repeat: clear") {
                    val now = view?.player?.currentPosition ?: 0L
                    val a = pointA
                    if (a == null) pointA = now
                    else if (pointB == null) { if (now > a + 500) pointB = now else toast(ctx, "B must be after A") }
                    else { pointA = null; pointB = null }
                    menu = false
                }
                item("Take screenshot") { menu = false; view?.let { screenshot(ctx, it) } }
                item("Video info") {
                    val player = view?.player
                    val entry = folder.getOrNull(index)
                    info = "Name: ${entry?.name ?: uri.lastPathSegment}\nFolder: ${entry?.folder ?: "Unknown"}\n" +
                        "Resolution: ${player?.videoSize?.width ?: 0} × ${player?.videoSize?.height ?: 0}\n" +
                        "Length: ${time(player?.duration ?: 0L)}"
                    menu = false
                }
                item("Reset zoom", zoom > 1f) { zoom = 1f; menu = false }
            }
        },
    )
    info?.let { details ->
        AlertDialog(onDismissRequest = { info = null }, title = { Text("Video info") }, text = { Text(details) }, confirmButton = { TextButton({ info = null }) { Text("OK") } })
    }
}
