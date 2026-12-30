package com.lumina.design

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Video(val uri: Uri, val name: String, val folder: String, val duration: Long, val added: Long)

fun loadVideos(ctx: Context): List<Video> = runCatching {
    val base = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    val cols = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.BUCKET_DISPLAY_NAME, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATE_ADDED)
    val out = mutableListOf<Video>()
    ctx.contentResolver.query(base, cols, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { c ->
        while (c.moveToNext()) out.add(Video(ContentUris.withAppendedId(base, c.getLong(0)), c.getString(1) ?: "Video", c.getString(2) ?: "Storage", c.getLong(3), c.getLong(4)))
    }
    out
}.getOrDefault(emptyList())

private fun frame(ctx: Context, uri: Uri, atMs: Long): Bitmap? {
    val reader = MediaMetadataRetriever()
    return try {
        reader.setDataSource(ctx, uri)
        reader.getFrameAtTime(atMs.coerceAtLeast(1000L) * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let {
            val width = minOf(it.width, 720)
            Bitmap.createScaledBitmap(it, width, (it.height * width / it.width).coerceAtLeast(1), true)
        }
    } catch (e: Exception) {
        null
    } finally {
        reader.release()
    }
}

/** atMs > 0 shows the frame where playback stopped. */
@Composable fun Thumb(uri: Uri, modifier: Modifier, atMs: Long = 0L) {
    val ctx = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, uri, atMs) {
        value = withContext(Dispatchers.IO) {
            val system = if (atMs == 0L && Build.VERSION.SDK_INT >= 29) runCatching { ctx.contentResolver.loadThumbnail(uri, Size(720, 720), null) }.getOrNull() else null
            system ?: frame(ctx, uri, atMs)
        }
    }
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Card), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Outlined.Movie, null, tint = Lime)
    }
}
