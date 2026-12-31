package com.lumina.design

import android.content.Context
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

data class SettingSpec(val category: String, val title: String, val values: List<String>, val description: String)

private val settingSpecs = listOf(
    SettingSpec("Appearance", "Theme mode", listOf("Dark", "Light", "AMOLED"), "Change the app surface and text theme."),
    SettingSpec("Appearance", "Accent color", listOf("Lime", "Mint", "Cyan", "Blue", "Violet", "Rose", "Amber"), "Apply an accent to active controls."),
    SettingSpec("Playback", "Resume playback", listOf("On", "Off"), "Restore the saved position for the last video."),
    SettingSpec("Playback", "Default speed", listOf("1.0", "0.5", "0.75", "1.25", "1.5", "1.75", "2.0"), "Playback speed used when a video opens."),
    SettingSpec("Playback", "Loop by default", listOf("On", "Off"), "Repeat the current video automatically."),
    SettingSpec("Playback", "Seek step (seconds)", listOf("5", "10", "15", "30"), "Jump interval for the rewind and forward buttons."),
    SettingSpec("Playback", "Auto-hide delay (seconds)", listOf("2", "3", "5", "10"), "Delay before playback controls hide."),
    SettingSpec("Playback", "Long-press speed", listOf("Off", "1.5", "2.0", "3.0"), "Temporarily change speed while holding the video."),
    SettingSpec("Gestures", "Double-tap seek", listOf("On", "Off"), "Enable double-tap left/right to seek."),
    SettingSpec("Gestures", "Swipe to seek", listOf("On", "Off"), "Enable horizontal swipe seeking."),
    SettingSpec("Gestures", "Brightness swipe", listOf("On", "Off"), "Swipe vertically on the left side to adjust brightness."),
    SettingSpec("Gestures", "Volume swipe", listOf("On", "Off"), "Swipe vertically on the right side to adjust volume."),
    SettingSpec("Video", "Aspect ratio", listOf("Fit", "Crop", "Stretch"), "Default video scaling mode."),
    SettingSpec("Video", "Orientation", listOf("Auto", "Landscape", "Portrait", "Follow system"), "Preferred player orientation."),
    SettingSpec("Video", "Keep screen on", listOf("On", "Off"), "Prevent the display from sleeping during playback."),
    SettingSpec("History", "Private mode", listOf("On", "Off"), "Do not save playback history or resume positions."),
    SettingSpec("History", "Continue watching", listOf("On", "Off"), "Show recent videos on the home screen."),
    SettingSpec("Controls", "Show lock button", listOf("On", "Off"), "Show the player lock control."),
    SettingSpec("Controls", "Show picture-in-picture", listOf("On", "Off"), "Show the PiP control in the player."),
    SettingSpec("Controls", "Show sleep timer", listOf("On", "Off"), "Show the sleep timer in the player dock."),
    SettingSpec("Controls", "Show subtitle control", listOf("On", "Off"), "Show subtitle selection in the player dock."),
    SettingSpec("Controls", "Show audio control", listOf("On", "Off"), "Show audio track selection in the player dock."),
    SettingSpec("Controls", "Show aspect ratio control", listOf("On", "Off"), "Show fit, crop and stretch control."),
    SettingSpec("Controls", "Show playback speed control", listOf("On", "Off"), "Show playback speed control."),
    SettingSpec("Controls", "Show rewind and forward", listOf("On", "Off"), "Show seek buttons around play and pause."),
    SettingSpec("Playback", "Start playback automatically", listOf("On", "Off"), "Automatically start when a video opens."),
    SettingSpec("Playback", "Remember playback speed", listOf("On", "Off"), "Reuse the last selected playback speed."),
    SettingSpec("Playback", "Audio focus", listOf("Pause on interruption", "Keep playing"), "Control playback during audio interruptions."),
    SettingSpec("Playback", "Resume threshold", listOf("0 seconds", "5 seconds", "10 seconds", "30 seconds"), "Ignore short positions when saving resume."),
    SettingSpec("Gestures", "Double-tap interval", listOf("5", "10", "15", "30"), "Seek distance for double-tap gestures."),
    SettingSpec("Gestures", "Volume gesture side", listOf("Right", "Left"), "Choose the side used for volume gestures."),
    SettingSpec("Gestures", "Brightness gesture side", listOf("Left", "Right"), "Choose the side used for brightness gestures."),
    SettingSpec("Audio", "Player volume", listOf("100%", "75%", "50%", "25%"), "Set the app playback volume level."),
    SettingSpec("Audio", "Preferred audio language", listOf("System", "English", "Hindi", "Odia"), "Prefer an audio track in this language when available."),
    SettingSpec("Subtitles", "Subtitle size", listOf("Normal", "Small", "Large", "Extra large"), "Change subtitle text size."),
    SettingSpec("Subtitles", "Subtitle text color", listOf("White", "Yellow", "Lime", "Cyan"), "Choose subtitle text color."),
    SettingSpec("Subtitles", "Subtitle background", listOf("Transparent", "Black", "Dark", "None"), "Choose subtitle background style."),
    SettingSpec("Subtitles", "Subtitle edge", listOf("None", "Outline", "Drop shadow"), "Improve subtitle readability."),
    SettingSpec("Subtitles", "Subtitle vertical position", listOf("Normal", "Low", "High"), "Adjust subtitle placement."),
    SettingSpec("Subtitles", "Preferred subtitle language", listOf("System", "English", "Hindi", "Odia", "None"), "Preferred subtitle language."),
    SettingSpec("Library", "Default library view", listOf("Folders", "Videos", "Recent"), "Choose the initial library tab."),
    SettingSpec("Library", "Home thumbnail size", listOf("Compact", "Comfortable", "Large"), "Adjust the horizontal video thumbnail cards on Home."),
    SettingSpec("Library", "Sort by", listOf("Date added", "Name", "Duration", "Folder"), "Choose default video sorting."),
    SettingSpec("Library", "Sort order", listOf("Descending", "Ascending"), "Choose sort direction."),
    SettingSpec("Library", "Show hidden folders", listOf("On", "Off"), "Include hidden folders in the library."),
    SettingSpec("Library", "Show hidden videos", listOf("On", "Off"), "Include videos hidden with the three-dot menu."),
    SettingSpec("Library", "Show file extensions", listOf("On", "Off"), "Show filename extensions."),
    SettingSpec("Library", "Remember library tab", listOf("On", "Off"), "Restore the last selected library tab."),
    SettingSpec("History", "Maximum recent videos", listOf("10", "20", "50", "100"), "Limit recent video history."),
    SettingSpec("History", "Clear history on exit", listOf("Off", "On"), "Clear recent history when leaving the app."),
    SettingSpec("Notifications", "Playback notification", listOf("On", "Off"), "Show media controls in notification shade."),
    SettingSpec("Notifications", "Notification buttons", listOf("Play/Pause + Seek", "Play/Pause only"), "Choose notification playback actions."),
    SettingSpec("Notifications", "Show video title", listOf("On", "Off"), "Show current video title in notification."),
)

fun Context.settings() = getSharedPreferences("settings", Context.MODE_PRIVATE)
fun Context.history() = getSharedPreferences("lumina", Context.MODE_PRIVATE)
fun Context.opt(title: String): String = settings().getString(title, null) ?: settingSpecs.firstOrNull { it.title == title }?.values?.firstOrNull() ?: when (title) {
    "Resume playback", "Loop by default", "Double-tap seek", "Swipe to seek", "Brightness swipe", "Volume swipe", "Keep screen on", "Continue watching", "Show lock button", "Show picture-in-picture", "Show sleep timer", "Show subtitle control", "Show audio control", "Show aspect ratio control", "Show playback speed control", "Show rewind and forward", "Start playback automatically", "Remember playback speed", "Haptic feedback", "Prevent accidental touches", "Show hidden folders", "Show file extensions", "Remember library tab", "Playback notification", "Show video title", "Animation" -> "On"
    "Private mode" -> "Off"
    else -> "Off"
}

fun applyAccent(name: String) {
    AccentName = name
    val light = IsLightTheme
    Lime = when (name) {
        "Mint" -> if (light) Color(0xFF176B51) else Color(0xFF69D6B5)
        "Cyan" -> if (light) Color(0xFF006874) else Color(0xFF54D9E8)
        "Blue" -> if (light) Color(0xFF0057A3) else Color(0xFF6EA8FF)
        "Violet" -> if (light) Color(0xFF6240A5) else Color(0xFFB69CFF)
        "Rose" -> if (light) Color(0xFFA8324A) else Color(0xFFFF8FA3)
        "Amber" -> if (light) Color(0xFF805000) else Color(0xFFFFB86B)
        else -> if (light) Color(0xFF526B00) else Color(0xFFC6F432)
    }
}
@Composable fun HomeTab(videos: List<Video>, recent: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    val savedUri = ctx.history().getString("last_uri", null)?.let(Uri::parse)
    val savedHero = savedUri?.let { u -> Video(u, ctx.history().getString("last_title", "Recently played") ?: "Recently played", "Recently played", ctx.history().getLong("last_duration", 0L), 0L) }
    val hero = if (ctx.opt("Resume playback") == "On" && ctx.opt("Private mode") != "On") (savedHero ?: recent.firstOrNull()) else null
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF4B3B8F), Color(0xFFC0566B), Color(0xFF1A1220))))) {
            if (hero != null) Thumb(hero.uri, Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().background(Glass, RoundedCornerShape(22.dp)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(22.dp)).padding(15.dp)) {
                Text(hero?.name ?: "Nothing playing yet", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val at = hero?.let { ctx.history().getLong(it.uri.toString(), 0L) } ?: 0L
                Text(if (hero == null) "Play a video to see it here" else if (at > 0) "${((hero.duration - at) / 60000).coerceAtLeast(1)} min left" else time(hero.duration), fontSize = 12.sp, color = Color(0xFFC9C9D4))
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(CircleShape).background(Lime).clickable { if (hero != null) play(hero.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PlayArrow, null, tint = Bg)
                    Text(if (at > 0) "  Resume" else "  Play", color = Bg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        val continueItems = recent.filter { it.uri != hero?.uri }
        if (ctx.opt("Continue watching") == "On" && continueItems.isNotEmpty()) {
            Text("Continue watching", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                continueItems.take(10).forEach { v ->
                    Column(Modifier.width(160.dp).clickable { play(v.uri) }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(94.dp).clip(RoundedCornerShape(16.dp))) {
                            Thumb(v.uri, Modifier.fillMaxSize())
                            val part = ctx.history().getLong(v.uri.toString(), 0L).toFloat() / v.duration.coerceAtLeast(1)
                            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(part.coerceIn(0f, 1f)).height(3.dp).background(Lime))
                        }
                        Text(v.name, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(time(v.duration), fontSize = 11.sp, color = Muted)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).clickable { pick() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x2226F432)), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.VideoFile, null, tint = Lime) }
            Column(Modifier.weight(1f)) { Text("Open a file", fontSize = 14.sp, fontWeight = FontWeight.SemiBold); Text("Browse videos on your phone", fontSize = 11.sp, color = Muted) }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable fun SettingsTab(onClear: () -> Unit, onEqualizer: () -> Unit = {}) {
    val ctx = LocalContext.current
    var search by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf("Appearance") }
    var refresh by remember { mutableIntStateOf(0) }
    var showEqualizer by remember { mutableStateOf(false) }
    val categories = settingSpecs.groupBy { it.category }
    val categoryIcons = mapOf(
        "Appearance" to Icons.Outlined.Palette,
        "Playback" to Icons.Outlined.PlayCircleOutline,
        "Gestures" to Icons.Outlined.TouchApp,
        "Video" to Icons.Outlined.Movie,
        "History" to Icons.Outlined.History,
        "Controls" to Icons.Outlined.Tune,
        "Audio" to Icons.Outlined.Equalizer,
        "Subtitles" to Icons.Outlined.ClosedCaption,
        "Library" to Icons.Outlined.VideoLibrary,
        "Notifications" to Icons.Outlined.Notifications
    )
    val visibleCount = settingSpecs.count {
        search.isBlank() || it.title.contains(search, true) ||
            it.description.contains(search, true) || it.category.contains(search, true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Lime.copy(alpha = .16f), Card, Card)))
                .border(1.dp, LocalContentColor.current.copy(alpha = .08f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                        .background(Lime.copy(alpha = if (IsLightTheme) .14f else .12f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Tune, null, tint = Lime, modifier = Modifier.size(24.dp)) }
                Column {
                    Text("Make Lumina yours", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("$visibleCount options · saved on this device", fontSize = 11.sp, color = Muted)
                }
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            placeholder = { Text("Search settings", color = Muted) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Lime,
                unfocusedBorderColor = LocalContentColor.current.copy(alpha = .18f),
                cursorColor = Lime,
                focusedTextColor = LocalContentColor.current,
                unfocusedTextColor = LocalContentColor.current,
                focusedContainerColor = Card,
                unfocusedContainerColor = Card,
            )
        )
        categories.forEach { (category, items) ->
            val visible = items.filter {
                search.isBlank() || it.title.contains(search, true) ||
                    it.description.contains(search, true) || it.category.contains(search, true)
            }
            if (visible.isNotEmpty()) {
                val open = expanded == category || search.isNotBlank()
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Card)
                        .border(1.dp, LocalContentColor.current.copy(alpha = .07f), RoundedCornerShape(22.dp))
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { expanded = if (open && search.isBlank()) "" else category }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                                .background(Lime.copy(alpha = if (IsLightTheme) .12f else .1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIcons[category] ?: Icons.Outlined.Tune, null, tint = Lime, modifier = Modifier.size(21.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(category, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("${visible.size} settings", color = Muted, fontSize = 10.sp)
                        }
                        Icon(
                            if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            null,
                            tint = Muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (open) {
                        visible.forEachIndexed { index, spec ->
                            var value by remember(spec.title, refresh) { mutableStateOf(ctx.opt(spec.title)) }
                            var menu by remember(spec.title) { mutableStateOf(false) }
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(spec.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(spec.description, fontSize = 10.sp, color = Muted, lineHeight = 14.sp)
                                    }
                                    if (spec.values == listOf("On", "Off")) {
                                        Switch(
                                            checked = value == "On",
                                            onCheckedChange = { checked ->
                                                val selected = if (checked) "On" else "Off"
                                                value = selected
                                                ctx.settings().edit().putString(spec.title, selected).apply()
                                                refresh++
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Lime,
                                                checkedBorderColor = Lime,
                                                uncheckedThumbColor = Muted,
                                                uncheckedTrackColor = Card,
                                                uncheckedBorderColor = Muted.copy(alpha = .65f),
                                            )
                                        )
                                    } else {
                                        Box {
                                            Surface(
                                                onClick = { menu = true },
                                                shape = RoundedCornerShape(14.dp),
                                                color = Lime.copy(alpha = if (IsLightTheme) .1f else .12f),
                                                contentColor = Lime,
                                                border = BorderStroke(1.dp, Lime.copy(alpha = .25f))
                                            ) {
                                                Row(
                                                    Modifier.padding(start = 11.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(value, color = Lime, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                    Icon(Icons.Outlined.ExpandMore, null, modifier = Modifier.size(17.dp))
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = menu,
                                                onDismissRequest = { menu = false },
                                                modifier = Modifier.background(Card)
                                            ) {
                                                spec.values.forEach { choice ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                choice,
                                                                color = if (choice == value) Lime else LocalContentColor.current,
                                                                fontSize = 13.sp
                                                            )
                                                        },
                                                        onClick = {
                                                            value = choice
                                                            ctx.settings().edit().putString(spec.title, choice).apply()
                                                            if (spec.title == "Accent color") applyAccent(choice)
                                                            if (spec.title == "Theme mode") when (choice) {
                                                                "Light" -> setAppTheme(light = true)
                                                                "AMOLED" -> setAppTheme(light = true, amoled = true)
                                                                else -> setAppTheme(light = false)
                                                            }
                                                            refresh++
                                                            menu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (index != visible.lastIndex) HorizontalDivider(color = LocalContentColor.current.copy(alpha = .12f), thickness = .5.dp)
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Card).border(1.dp, LocalContentColor.current.copy(alpha = .07f), RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Audio tools", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Line(Icons.Outlined.Equalizer, "Audio equalizer", "5-band sound tuning, bass boost and virtualizer") { showEqualizer = true }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Card).border(1.dp, LocalContentColor.current.copy(alpha = .07f), RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Storage & maintenance", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Line(Icons.Outlined.History, "Clear history", "Remove recent videos and saved resume positions", onClear)
            Line(Icons.Outlined.RestartAlt, "Reset settings", "Restore all supported settings to defaults") {
                ctx.settings().edit().clear().apply()
                setAppTheme(light = false)
                applyAccent("Lime")
                expanded = "Appearance"; refresh++
            }
            Text("Settings are saved on this device and applied by the relevant player, library and notification controls.", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
        }
    }
    if (showEqualizer) AudioEqualizerDialog { showEqualizer = false }
}
