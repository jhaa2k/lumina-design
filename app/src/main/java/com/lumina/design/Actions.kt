package com.lumina.design

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

fun Context.hidden(): Set<String> = settings().getStringSet("hidden", emptySet()).orEmpty()

@Composable fun VideoMenu(v: Video, changed: () -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(v.name) }
    fun toast(text: String) = Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()
    fun rename() {
        val ext = v.name.substringAfterLast('.', "")
        val full = if (name.contains('.') || ext.isEmpty()) name else "$name.$ext"
        val values = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, full) }
        val done = runCatching { ctx.contentResolver.update(v.uri, values, null, null) > 0 }.getOrDefault(false)
        if (done) changed() else toast("Could not rename this video")
    }
    val write = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { if (it.resultCode == Activity.RESULT_OK) rename() }
    val delete = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { if (it.resultCode == Activity.RESULT_OK) changed() }

    Box {
        IconButton({ open = true }) { Icon(Icons.Outlined.MoreVert, "More options") }
        DropdownMenu(open, { open = false }) {
            listOf("Share", "Rename", "Delete", "Hide", "Info").forEach { item ->
                DropdownMenuItem(text = { Text(item) }, onClick = {
                    open = false
                    when (item) {
                        "Share" -> {
                            val send = Intent(Intent.ACTION_SEND).setType("video/*").putExtra(Intent.EXTRA_STREAM, v.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            ctx.startActivity(Intent.createChooser(send, "Share video"))
                        }
                        "Delete" -> if (Build.VERSION.SDK_INT >= 30) delete.launch(IntentSenderRequest.Builder(MediaStore.createDeleteRequest(ctx.contentResolver, listOf(v.uri)).intentSender).build()) else toast("Delete needs Android 11 or newer")
                        "Rename" -> if (Build.VERSION.SDK_INT >= 30) dialog = "Rename" else toast("Rename needs Android 11 or newer")
                        "Hide" -> { ctx.settings().edit().putStringSet("hidden", ctx.hidden() + v.uri.toString()).apply(); changed() }
                        else -> dialog = "Info"
                    }
                })
            }
        }
    }
    if (dialog.isNotEmpty()) AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text(dialog) },
        text = { if (dialog == "Rename") OutlinedTextField(name, { name = it }, singleLine = true) else Text("${v.name}\nFolder: ${v.folder}\nLength: ${time(v.duration)}") },
        confirmButton = {
            TextButton({
                if (dialog == "Rename" && name.isNotBlank() && Build.VERSION.SDK_INT >= 30) write.launch(IntentSenderRequest.Builder(MediaStore.createWriteRequest(ctx.contentResolver, listOf(v.uri)).intentSender).build())
                dialog = ""
            }) { Text("OK") }
        },
        dismissButton = { TextButton({ dialog = "" }) { Text("Cancel") } },
    )
}

@Composable fun VideoRow(v: Video, play: (Uri) -> Unit, changed: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { play(v.uri) }, verticalAlignment = Alignment.CenterVertically) {
        Thumb(v.uri, Modifier.size(96.dp, 60.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(v.name, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${v.folder} · ${time(v.duration)}", fontSize = 11.sp, color = Muted)
        }
        VideoMenu(v, changed)
    }
}

@Composable fun VideoCard(v: Video, modifier: Modifier, height: Dp, play: (Uri) -> Unit, changed: () -> Unit) {
    Column(modifier.clickable { play(v.uri) }) {
        Thumb(v.uri, Modifier.fillMaxWidth().height(height))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(v.name, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(time(v.duration), fontSize = 10.sp, color = Muted)
            }
            VideoMenu(v, changed)
        }
    }
}

fun LazyListScope.libraryItems(
    ctx: Context, mode: String, setMode: (String) -> Unit, folder: String?, setFolder: (String?) -> Unit,
    query: String, setQuery: (String) -> Unit, grid: Boolean, setGrid: (Boolean) -> Unit,
    videos: List<Video>, recent: List<Video>, play: (Uri) -> Unit, changed: () -> Unit, refresh: () -> Unit,
) {
    item {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Folders", "Videos", "Recent").forEach { Chip(it, mode == it) { setMode(it) } }
            Chip(if (grid) "List view" else "Grid view") { setGrid(!grid) }
            Chip("Refresh", click = refresh)
        }
    }
    item { OutlinedTextField(query, setQuery, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape, placeholder = { Text("Search videos") }) }
    if (folder != null) item { Line(Icons.Outlined.ArrowBack, folder, "Back to folders") { setFolder(null) } }
    if (videos.isEmpty()) item { Text("No videos found. Allow video access, then tap Refresh.", color = Muted, fontSize = 13.sp) }
    if (mode == "Folders" && folder == null && query.isBlank()) {
        items(videos.groupBy { it.folder }.toList()) { (name, list) -> Line(Icons.Outlined.Folder, name, "${list.size} videos") { setFolder(name) } }
    } else {
        val shown = (if (mode == "Recent") recent else videos).filter { (folder == null || it.folder == folder) && it.name.contains(query, true) }
        if (grid) items(shown.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { VideoCard(it, Modifier.weight(1f), 100.dp, play, changed) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        } else items(shown) { VideoRow(it, play, changed) }
    }
    if (ctx.hidden().isNotEmpty()) item {
        Line(Icons.Outlined.Visibility, "Unhide all", "${ctx.hidden().size} hidden videos") { ctx.settings().edit().remove("hidden").apply(); changed() }
    }
}
