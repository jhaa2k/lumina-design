package com.lumina.design

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

val LightBg = Color(0xFFF6F9EC)

/** Colours from section 1.1 of the app plan. */
fun applyPlanTheme(ctx: Context) {
    val night = ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    var mode = ctx.settings().getString("Theme mode", "Dark")
    if (mode == "System") mode = if (night) "Dark" else "Light"
    when (mode) {
        "Light" -> { Bg = LightBg; Card = Color.White; Muted = Color(0xFF56603F) }
        "AMOLED" -> { Bg = Color.Black; Card = Color(0xFF101410); Muted = Color(0xFFAEB89A) }
        else -> { Bg = Color(0xFF11150C); Card = Color(0xFF1C2213); Muted = Color(0xFFAEB89A) }
    }
}

private class Row_(val group: String, val title: String, val note: String, val values: String)

private const val ON = "On,Off"
private val rows = listOf(
    Row_("Appearance", "Theme mode", "Dark, light or follow the phone", "Dark,Light,System,AMOLED"),
    Row_("Appearance", "Accent color", "Colour of active controls", "Lime,Mint,Cyan,Blue,Violet,Rose,Amber"),
    Row_("Playback", "Resume playback", "Continue where you stopped", ON),
    Row_("Playback", "Resume threshold", "Ignore very short positions", "0 seconds,5 seconds,10 seconds,30 seconds"),
    Row_("Playback", "Start playback automatically", "Play when a video opens", ON),
    Row_("Playback", "Default speed", "Speed for new videos", "1.0,0.5,0.75,1.25,1.5,1.75,2.0"),
    Row_("Playback", "Remember playback speed", "Reuse your last speed", ON),
    Row_("Playback", "Loop by default", "Repeat the current video", ON),
    Row_("Playback", "Seek step (seconds)", "Rewind and forward jump", "5,10,15,30"),
    Row_("Playback", "Auto-hide delay (seconds)", "Hide controls after", "2,3,5,10"),
    Row_("Playback", "Long-press speed", "Speed while holding", "Off,1.5,2.0,3.0"),
    Row_("Playback", "Audio focus", "Calls and other audio", "Pause on interruption,Keep playing"),
    Row_("Gestures", "Double-tap seek", "Tap left or right twice", ON),
    Row_("Gestures", "Double-tap interval", "Seconds per double tap", "5,10,15,30"),
    Row_("Gestures", "Swipe to seek", "Swipe across the video", ON),
    Row_("Gestures", "Volume swipe", "Swipe up and down", ON),
    Row_("Gestures", "Brightness swipe", "Swipe up and down", ON),
    Row_("Gestures", "Volume gesture side", "Screen side for volume", "Right,Left"),
    Row_("Gestures", "Brightness gesture side", "Screen side for brightness", "Left,Right"),
    Row_("Controls", "Show lock button", "Player lock", ON),
    Row_("Controls", "Show picture-in-picture", "Floating window", ON),
    Row_("Controls", "Show sleep timer", "Timer in the dock", ON),
    Row_("Controls", "Show subtitle control", "Subtitle button", ON),
    Row_("Controls", "Show audio control", "Audio track button", ON),
    Row_("Controls", "Show aspect ratio control", "Fit, crop and stretch", ON),
    Row_("Controls", "Show playback speed control", "Speed button", ON),
    Row_("Controls", "Show rewind and forward", "Seek buttons", ON),
    Row_("Video", "Aspect ratio", "Default video scaling", "Fit,Crop,Stretch"),
    Row_("Video", "Orientation", "Player rotation", "Auto,Landscape,Portrait,Follow system"),
    Row_("Video", "Night filter", "Warm tint over videos", "Off,On"),
    Row_("Video", "Keep screen on", "While playing", ON),
    Row_("Audio and equaliser", "Player volume", "App playback level", "100%,75%,50%,25%"),
    Row_("Audio and equaliser", "Preferred audio language", "Picked when available", "System,English,Hindi,Odia"),
    Row_("Subtitles", "Subtitle size", "Text size", "Normal,Small,Large,Extra large"),
    Row_("Subtitles", "Subtitle text color", "Text colour", "White,Yellow,Lime,Cyan"),
    Row_("Subtitles", "Subtitle background", "Behind the text", "Transparent,Black,Dark,None"),
    Row_("Subtitles", "Subtitle edge", "Readability", "None,Outline,Drop shadow"),
    Row_("Subtitles", "Subtitle vertical position", "Placement", "Normal,Low,High"),
    Row_("Subtitles", "Preferred subtitle language", "Picked when available", "System,English,Hindi,Odia,None"),
    Row_("Library", "Default library view", "First library tab", "Folders,Videos,Recent"),
    Row_("Library", "Sort by", "Video order", "Date added,Name,Duration,Folder"),
    Row_("Library", "Sort order", "Direction", "Descending,Ascending"),
    Row_("Library", "Home thumbnail size", "Cards on Home", "Compact,Comfortable,Large"),
    Row_("Library", "Show hidden folders", "Include hidden folders", ON),
    Row_("Library", "Show hidden videos", "Include videos you hid", ON),
    Row_("Library", "Show file extensions", "Such as .mp4", ON),
    Row_("Library", "Remember library tab", "Reopen the last tab", ON),
    Row_("History", "Private mode", "Save no history", "On,Off"),
    Row_("History", "Continue watching", "Show on Home", ON),
    Row_("History", "Maximum recent videos", "History limit", "10,20,50,100"),
    Row_("History", "Clear history on exit", "Forget when the app closes", "Off,On"),
    Row_("Notifications", "Playback notification", "Controls in the shade", ON),
    Row_("Notifications", "Notification buttons", "Which actions show", "Play/Pause + Seek,Play/Pause only"),
    Row_("Notifications", "Show video title", "In the notification", ON),
)

private val icons = mapOf(
    "Appearance" to Icons.Outlined.Palette, "Playback" to Icons.Outlined.PlayCircle, "Gestures" to Icons.Outlined.TouchApp,
    "Controls" to Icons.Outlined.Tune, "Video" to Icons.Outlined.Movie, "Audio and equaliser" to Icons.Outlined.GraphicEq,
    "Subtitles" to Icons.Outlined.ClosedCaption, "Library" to Icons.Outlined.VideoLibrary, "History" to Icons.Outlined.History,
    "Notifications" to Icons.Outlined.Notifications,
)

@Composable fun ModernSettings(onClear: () -> Unit) {
    val ctx = LocalContext.current
    var search by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("All") }
    var picking by remember { mutableStateOf<Row_?>(null) }
    var equaliser by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    val accent = if (Bg == LightBg) Color(0xFF476000) else Lime
    val values = remember(version) { rows.associate { it.title to ctx.opt(it.title) } }

    fun save(title: String, value: String) {
        ctx.settings().edit().putString(title, value).apply()
        if (title == "Accent color") applyAccent(value)
        if (title == "Theme mode") applyPlanTheme(ctx)
        version++
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextField(
            search, { search = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
            placeholder = { Text("Search settings") },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = accent) },
            trailingIcon = { if (search.isNotEmpty()) IconButton({ search = "" }) { Icon(Icons.Outlined.Close, "Clear search") } },
            colors = TextFieldDefaults.colors(focusedContainerColor = Card, unfocusedContainerColor = Card, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf("All") + icons.keys).forEach { name -> Chip(name, group == name) { group = name } }
        }
        val shown = rows.filter {
            (search.isNotBlank() || group == "All" || it.group == group) &&
                (it.title.contains(search, true) || it.note.contains(search, true) || it.group.contains(search, true))
        }
        if (shown.isEmpty()) Text("No settings match your search.", color = Muted, fontSize = 12.sp)
        shown.groupBy { it.group }.forEach { (name, list) ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                icons[name]?.let { Icon(it, null, Modifier.size(20.dp), accent) }
                Text(name, Modifier.padding(start = 10.dp), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card)) {
                list.forEachIndexed { i, row ->
                    val value = values.getValue(row.title)
                    val toggle = row.values == ON || row.values == "Off,On"
                    Setting(row.title, row.note, { if (toggle) save(row.title, if (value == "On") "Off" else "On") else picking = row }) {
                        if (toggle) Switch(value == "On", { save(row.title, if (it) "On" else "Off") }, colors = SwitchDefaults.colors(checkedTrackColor = Lime, checkedThumbColor = Ink))
                        else Text(value, Modifier.widthIn(max = 130.dp).background(Lime.copy(alpha = .16f), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp), color = accent, fontSize = 12.sp)
                    }
                    if (i < list.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Muted.copy(alpha = .15f))
                }
                if (name == "Audio and equaliser") Setting("Equaliser", "Presets, bands and bass boost", { equaliser = true }) { Icon(Icons.Outlined.ChevronRight, null, tint = accent) }
            }
        }
        if (search.isBlank() && (group == "All" || group == "History")) Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Card)) {
            Setting("Clear history now", "Recent list and resume points", onClear) { Icon(Icons.Outlined.DeleteSweep, null, tint = accent) }
            Setting("Reset settings", "Back to the defaults", { confirm = true }) { Icon(Icons.Outlined.RestartAlt, null, tint = accent) }
        }
    }

    picking?.let { row ->
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text(row.title) },
            confirmButton = { TextButton({ picking = null }) { Text("Close", color = accent) } },
            text = {
                Column {
                    row.values.split(",").forEach { choice ->
                        Row(Modifier.fillMaxWidth().clip(CircleShape).clickable { save(row.title, choice); picking = null }.heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(choice, Modifier.weight(1f))
                            if (values[row.title] == choice) Icon(Icons.Outlined.Check, "Selected", tint = accent)
                        }
                    }
                }
            },
        )
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Reset settings?") },
        text = { Text("All options go back to their defaults. Your watch history stays.") },
        confirmButton = {
            TextButton({
                ctx.settings().edit().clear().putBoolean("lime_default", true).apply()
                applyAccent("Lime")
                applyPlanTheme(ctx)
                version++
                confirm = false
            }) { Text("Reset", color = accent) }
        },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel", color = accent) } },
    )
    if (equaliser) AudioEqualizerDialog { equaliser = false }
}

@Composable private fun Setting(title: String, note: String, click: () -> Unit, end: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 14.sp)
            Text(note, fontSize = 11.sp, color = Muted)
        }
        end()
    }
}
