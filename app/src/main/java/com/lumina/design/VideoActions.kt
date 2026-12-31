package com.lumina.design

import android.content.ContentValues
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable private fun VideoActions(video: Video, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var renameDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    var newName by remember(video.name) { mutableStateOf(video.name.substringBeforeLast(".", video.name)) }

    fun renameNow() {
        val ext = video.name.substringAfterLast(".", "")
        val finalName = newName.trim().let { if (ext.isNotBlank() && !it.endsWith(".$ext", true)) "$it.$ext" else it }
        if (finalName.isBlank()) return
        runCatching {
            val values = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, finalName) }
            ctx.contentResolver.update(video.uri, values, null, null)
        }.onSuccess { onChanged(); Toast.makeText(ctx, "Video renamed", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(ctx, "Rename permission was not granted", Toast.LENGTH_LONG).show() }
    }

    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) onChanged()
    }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) renameNow()
    }

    Box {
        IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.MoreVert, "Video options", tint = Muted)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.background(Card)) {
            DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Outlined.Share, null) }, onClick = {
                menu = false
                val share = Intent(Intent.ACTION_SEND).apply { type = "video/*"; putExtra(Intent.EXTRA_STREAM, video.uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                ctx.startActivity(Intent.createChooser(share, "Share video"))
            })
            DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) }, onClick = { menu = false; renameDialog = true })
            val hiddenNow = video.uri.toString() in ctx.settings().getStringSet("hidden_videos", emptySet()).orEmpty()
            DropdownMenuItem(text = { Text(if (hiddenNow) "Show in library" else "Hide from library") }, leadingIcon = { Icon(if (hiddenNow) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, null) }, onClick = {
                menu = false
                val hidden = ctx.settings().getStringSet("hidden_videos", emptySet()).orEmpty().toMutableSet()
                if (hiddenNow) hidden.remove(video.uri.toString()) else hidden.add(video.uri.toString())
                ctx.settings().edit().putStringSet("hidden_videos", hidden).apply()
                onChanged()
            })
            DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) }, onClick = { menu = false; deleteDialog = true })
        }
    }

    if (renameDialog) AlertDialog(
        onDismissRequest = { renameDialog = false },
        title = { Text("Rename video") },
        text = { OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("File name") }) },
        confirmButton = {
            TextButton(onClick = {
                renameDialog = false
                if (Build.VERSION.SDK_INT >= 30) {
                    runCatching { MediaStore.createWriteRequest(ctx.contentResolver, listOf(video.uri)) }
                        .onSuccess { writeLauncher.launch(IntentSenderRequest.Builder(it.intentSender).build()) }
                        .onFailure { Toast.makeText(ctx, "Could not request rename permission", Toast.LENGTH_LONG).show() }
                } else renameNow()
            }) { Text("Save", color = Lime) }
        },
        dismissButton = { TextButton(onClick = { renameDialog = false }) { Text("Cancel") } },
        containerColor = Card
    )

    if (deleteDialog) AlertDialog(
        onDismissRequest = { deleteDialog = false },
        title = { Text("Delete video?") },
        text = { Text("This removes the original file from your device. This cannot be undone.") },
        confirmButton = {
            TextButton(onClick = {
                deleteDialog = false
                if (Build.VERSION.SDK_INT >= 30) {
                    runCatching { MediaStore.createDeleteRequest(ctx.contentResolver, listOf(video.uri)) }
                        .onSuccess { deleteLauncher.launch(IntentSenderRequest.Builder(it.intentSender).build()) }
                        .onFailure { Toast.makeText(ctx, "Could not request delete permission", Toast.LENGTH_LONG).show() }
                } else {
                    runCatching { ctx.contentResolver.delete(video.uri, null, null) }
                        .onSuccess { onChanged() }
                        .onFailure { Toast.makeText(ctx, "Delete permission was denied", Toast.LENGTH_LONG).show() }
                }
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text("Cancel") } },
        containerColor = Card
    )
}

@Composable fun VideoRow(v: Video, play: (Uri) -> Unit, onChanged: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().animateContentSize(tween(220)).clip(RoundedCornerShape(14.dp)).clickable { play(v.uri) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Thumb(v.uri, Modifier.size(100.dp, 64.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(v.name.substringBeforeLast(".", v.name), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${v.folder} · ${time(v.duration)}", fontSize = 10.sp, color = Muted, maxLines = 1)
        }
        VideoActions(v, onChanged)
    }
}

@Composable fun VideoGridCard(v: Video, play: (Uri) -> Unit, onChanged: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().animateContentSize(tween(240)).clip(RoundedCornerShape(20.dp))
            .background(Card).clickable { play(v.uri) }.padding(9.dp)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.58f).clip(RoundedCornerShape(14.dp))) {
            Thumb(v.uri, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .42f)))))
            Box(
                Modifier.align(Alignment.Center).size(38.dp).clip(CircleShape)
                    .background(Color.Black.copy(alpha = .58f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.PlayArrow, null, tint = Color.White, modifier = Modifier.size(23.dp)) }
            Text(
                time(v.duration),
                Modifier.align(Alignment.BottomEnd).padding(7.dp)
                    .background(Color.Black.copy(alpha = .72f), RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(v.name.substringBeforeLast(".", v.name), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(v.folder, fontSize = 9.sp, color = Muted, maxLines = 1)
            }
            VideoActions(v, onChanged)
        }
    }
}
