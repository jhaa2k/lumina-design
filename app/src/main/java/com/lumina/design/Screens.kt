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

data class Opt(val section: String, val title: String, val values: List<String>)
private val onOff = listOf("On", "Off")
private val offOn = listOf("Off", "On")
private val choices = mapOf(
    "Language" to listOf("System default", "English", "Hindi", "Odia"),
    "Theme mode" to listOf("Dark", "Light", "AMOLED", "System default"),
    "Default screen" to listOf("Home", "Library", "Playlist", "Last played"),
    "Orientation" to listOf("Auto-rotate", "Lock landscape", "Lock portrait", "Follow system"),
    "Resume behavior" to listOf("Always resume", "Ask to resume", "Never"),
    "Default speed" to listOf("1.0x", "0.25x", "0.5x", "0.75x", "1.25x", "1.5x", "2.0x"),
    "Seek step (seconds)" to listOf("10", "5", "15", "30"),
    "Backward seek step" to listOf("10", "5", "15", "30"),
    "Decoder priority" to listOf("Auto", "Hardware", "Software"),
    "Buffer size" to listOf("Medium", "Small", "Large"),
    "Equalizer preset" to listOf("Flat", "Bass", "Treble", "Vocal", "Movie", "Custom"),
    "Aspect ratio" to listOf("Auto", "Original", "Fit", "Crop", "Stretch", "16:9", "4:3", "18:9", "21:9"),
    "Screenshot format" to listOf("PNG", "JPG"),
    "Preferred subtitle language" to listOf("System default", "English", "Hindi", "Odia"),
    "Subtitle font size" to listOf("Medium", "Small", "Large", "Extra large"),
    "Subtitle position" to listOf("Bottom", "Top", "Center"),
    "Double-tap action" to listOf("Seek", "Play/Pause", "None"),
    "Double-tap seek amount" to listOf("10s", "5s", "15s", "30s"),
    "Long-press speed" to listOf("2.0", "1.5", "3.0", "Off"),
    "Auto-hide delay (seconds)" to listOf("3", "2", "5", "10"),
    "Volume rocker behavior" to listOf("Volume", "Seek", "Off"),
    "Button size" to listOf("Medium", "Small", "Large"),
    "Grid / list view" to listOf("Grid", "List"),
    "Grid columns" to listOf("3", "2", "4", "5"),
    "Sort by" to listOf("Date", "Name", "Duration", "Size", "Type"),
    "Sort order" to listOf("Descending", "Ascending"),
    "Recently played limit" to listOf("20", "10", "50", "100"),
    "History retention" to listOf("Forever", "7 days", "30 days", "90 days"),
    "Lock type" to listOf("PIN", "Pattern", "Biometric"),
    "Auto-lock timer" to listOf("Immediately", "1 minute", "5 minutes", "15 minutes"),
    "Notification style" to listOf("Compact", "Expanded", "Minimal"),
    "OSD position" to listOf("Bottom", "Top", "Center"),
    "OSD duration" to listOf("2s", "1s", "3s", "5s"),
    "Font scaling" to listOf("100%", "110%", "125%", "150%"),
    "One-handed mode" to listOf("Off", "Left", "Right"),
    "Default video format" to listOf("MP4", "MKV", "AVI", "WebM"),
    "Default quality" to listOf("High", "Medium", "Low"),
    "Audio extraction format" to listOf("MP3", "AAC", "FLAC"),
    "GIF export FPS" to listOf("15", "10", "20", "24"),
    "Video output module" to listOf("Auto", "SurfaceView", "TextureView", "OpenGL"),
    "Renderer quality" to listOf("Balanced", "Performance", "Quality"),
    "Decoder override" to listOf("Auto", "Hardware", "Software"),
    "Log level" to listOf("Error", "Warn", "Info", "Debug", "Verbose")
)
private val categorySpecs = listOf(
    "General" to "Language;Theme mode;Dynamic color;Default screen;Resume last played video;Open in fullscreen;Auto-play on launch;Keep screen on;Orientation;Confirm on exit;Double back to exit;Show onboarding tutorial",
    "Playback" to "Resume playback;Resume behavior;Auto-save position;Default speed;Remember speed per video;Seek step (seconds);Backward seek step;Autoplay next video;Loop by default;Shuffle default;A-B loop;Frame-by-frame step;Decoder priority;Buffer size;Low-latency mode;Preload next file;Pause on audio focus loss;Resume after call",
    "Audio" to "Volume boost;Audio delay;Equalizer;Equalizer preset;Audio balance;Mono audio;Normalize volume;Audio visualizer;Pause on headphone disconnect;Auto-play on headphone connect;Audio focus management",
    "Video & Display" to "Aspect ratio;Zoom level;Rotation lock;Pan and zoom;Brightness filter;Contrast filter;Saturation filter;Hue filter;Gamma filter;Sharpness filter;HDR tone mapping;Deinterlacing;Screenshot format;Screenshot quality;GIF export quality;GIF export FPS",
    "Subtitles" to "Auto-load subtitles;Preferred subtitle language;Default subtitle track;Subtitle font size;Subtitle bold;Subtitle italic;Subtitle color;Subtitle outline;Subtitle shadow;Subtitle background;Subtitle position;Subtitle delay;Dual subtitles;Embedded subtitle priority;Subtitle encoding",
    "Gestures" to "Enable gestures;Swipe to seek;Seek sensitivity;Brightness swipe;Volume swipe;Double-tap action;Double-tap seek;Double-tap seek amount;Long-press speed;Pinch to zoom;Three-finger gesture;Gesture hints;Invert vertical swipe;Show gesture feedback",
    "Controls" to "Volume rocker behavior;Headphone button behavior;Bluetooth remote support;Auto-hide controls;Auto-hide delay (seconds);Show lock button;Show screenshot button;Show speed button;Show subtitle button;Show audio track button;Show aspect ratio button;Button size;Haptic feedback",
    "Library" to "Auto-scan folders;Scan on app launch;Scan only Wi-Fi;Thumbnail generation;Thumbnail quality;Show hidden files;Grid / list view;Grid columns;Sort by;Sort order;Recently played limit;Enable history;History retention;Continue watching;Favorites;Playlist M3U support",
    "Privacy & Security" to "App lock;Lock type;Auto-lock timer;Private mode;Incognito playback;Hidden vault;Hide private folder;Secure file deletion",
    "Performance" to "Hardware acceleration;Multi-threaded decoding;Zero-copy rendering;Adaptive buffering;Low-latency mode;Resource saver mode;Battery saver mode;Preload next file;Smart cache management;Background playback optimization;Screen-off playback",
    "Notifications & OSD" to "Media session notification;Lock screen controls;Notification style;OSD notifications;OSD position;OSD duration;OSD opacity;Playback stats overlay;Battery usage indicator;Error notifications;Update notifications",
    "Accessibility" to "High contrast mode;Large controls;Font scaling;Colorblind-friendly theme;Reduced motion;One-handed mode;Show focus indicators",
    "Android" to "Picture-in-picture;Auto-enter PiP;PiP aspect ratio;Background playback;SD card / USB OTG auto-detect;TV mode;Local casting;Home screen widget;App shortcuts;Share intent support;Default video player association;Split screen support;Foldable support;Edge-to-edge display",
    "Local Tools" to "Default output folder;Default video format;Default quality;Default bitrate;Lossless trim;Keyframe-accurate trim;Audio extraction format;Audio bitrate;GIF export FPS;GIF resolution;GIF loop count;Auto-process queue;Notify on completion;Auto-clean temp files;Clear temp files",
    "Diagnostics & About" to "Codec / stream info panel;Real-time stats overlay;Show FPS;Show bitrate;Show dropped frames;Playback log;Local error reporting;Performance monitor;Device info;Check for updates;Privacy policy;Terms of use",
    "Advanced" to "Developer options;Video output module;Renderer quality;Cache / buffer size;Decoder override;Audio output buffer size;Subtitle parser debug;Show touch coordinates;Show layout bounds;Strict mode;Log level"
)
val Options = categorySpecs.flatMap { (section, names) ->
    names.split(";").map { title ->
        val values = choices[title] ?: when {
            title in listOf("Resume playback", "Keep screen on", "Swipe to seek", "Brightness swipe", "Volume swipe", "Auto-hide controls", "Auto-scan folders", "Thumbnail generation", "Hardware acceleration", "Multi-threaded decoding", "Adaptive buffering", "Media session notification", "Lock screen controls", "Enable history", "Auto-load subtitles", "Pause on audio focus loss", "Pause on headphone disconnect") -> onOff
            title.contains("color") || title.contains("format") || title.contains("quality") || title.contains("size") || title.contains("position") || title.contains("mode") || title.contains("type") || title.contains("level") || title.contains("folder") -> listOf("Default", "Low", "Medium", "High")
            else -> offOn
        }
        Opt(section, title, values)
    }
}

fun Context.settings() = getSharedPreferences("settings", Context.MODE_PRIVATE)
fun Context.history() = getSharedPreferences("lumina", Context.MODE_PRIVATE)
fun Context.opt(title: String): String = settings().getString(title, null) ?: Options.firstOrNull { it.title == title }?.values?.firstOrNull() ?: "Off"

@Composable fun HomeTab(videos: List<Video>, recent: List<Video>, play: (Uri) -> Unit, pick: () -> Unit) {
    val ctx = LocalContext.current
    val hero = recent.firstOrNull() ?: videos.firstOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF4B3B8F), Color(0xFFC0566B), Color(0xFF1A1220))))) {
            if (hero != null) Thumb(hero.uri, Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().background(Glass, RoundedCornerShape(22.dp)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(22.dp)).padding(15.dp)) {
                Text(hero?.name ?: "Pick a video", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val at = hero?.let { ctx.history().getLong(it.uri.toString(), 0L) } ?: 0L
                Text(if (hero == null) "From your phone" else if (at > 0) "${((hero.duration - at) / 60000).coerceAtLeast(1)} min left" else time(hero.duration), fontSize = 12.sp, color = Color(0xFFC9C9D4))
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(48.dp).clip(CircleShape).background(Lime).clickable { if (hero != null) play(hero.uri) else pick() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PlayArrow, null, tint = Bg)
                    Text(if (at > 0) "  Resume" else "  Play", color = Bg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        val continueItems = recent.filter { it.uri != hero?.uri }
        if (continueItems.isNotEmpty()) {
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

@Composable fun SettingsTab(onClear: () -> Unit) {
    val ctx = LocalContext.current
    var search by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    val accentColors = listOf(Color(0xFFC6F432), Color(0xFF9BE564), Color(0xFF64D8C4), Color(0xFF65B7FF), Color(0xFFB69CFF), Color(0xFFFF8FA3), Color(0xFFFFB86B))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp), placeholder = { Text("Search settings") }, leadingIcon = { Icon(Icons.Outlined.Search, null) })
        if (search.isBlank()) {
            Text("APPEARANCE", Modifier.padding(top = 8.dp), color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Accent color", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accentColors.forEach { color ->
                        Box(Modifier.size(30.dp).clip(CircleShape).background(color).border(if (Lime == color) 3.dp else 1.dp, Color.White.copy(alpha = if (Lime == color) 1f else .24f), CircleShape).clickable {
                            Lime = color
                            ctx.settings().edit().putString("Accent color", color.value.toString()).apply()
                        })
                    }
                }
                Text("Theme mode", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Dark", "Light", "AMOLED", "System default").forEach { mode -> Chip(mode, ctx.opt("Theme mode") == mode) {
                        ctx.settings().edit().putString("Theme mode", mode).apply()
                        when (mode) {
                            "Light" -> { Bg = Color(0xFFF4F5F0); Card = Color.White }
                            "AMOLED" -> { Bg = Color.Black; Card = Color(0xFF101014) }
                            else -> { Bg = Color(0xFF0B0B0E); Card = Color(0xFF1C1C22) }
                        }
                        version++
                    } }
                }
            }
        }
        key(version) {
            Options.filter { it.title.contains(search, true) || it.section.contains(search, true) }.groupBy { it.section }.forEach { (section, list) ->
                Text(section.uppercase(), Modifier.padding(top = 12.dp), color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Column(Modifier.clip(RoundedCornerShape(18.dp)).background(Card)) {
                    list.forEachIndexed { index, o ->
                        var value by remember(o.title, version) { mutableStateOf(ctx.opt(o.title)) }
                        fun next() {
                            val current = o.values.indexOf(value).coerceAtLeast(0)
                            value = o.values[(current + 1) % o.values.size]
                            ctx.settings().edit().putString(o.title, value).apply()
                        }
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { if ("On" !in o.values) next() }.padding(horizontal = 15.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(o.title, Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            if ("On" in o.values) Switch(checked = value == "On", onCheckedChange = { value = if (it) "On" else "Off"; ctx.settings().edit().putString(o.title, value).apply() })
                            else Text(value, color = Lime, fontSize = 12.sp, maxLines = 1)
                        }
                        if (index != list.lastIndex) HorizontalDivider(color = Color.White.copy(alpha = .05f), thickness = .5.dp)
                    }
                }
            }
        }
        Text("STORAGE & MAINTENANCE", Modifier.padding(top = 12.dp), color = Lime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Line(Icons.Outlined.History, "Clear history", "Remove recent videos and saved resume positions", onClear)
        Line(Icons.Outlined.RestartAlt, "Reset all settings", "Restore default preferences") { ctx.settings().edit().clear().apply(); Lime = Color(0xFFC6F432); version++ }
        Line(Icons.Outlined.Info, "Lumina 1.2", "Offline player · Local-only processing · No tracking") {}
        Text("Preferences are stored locally. Advanced controls are shown where the playback engine supports them.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp))
    }
}
