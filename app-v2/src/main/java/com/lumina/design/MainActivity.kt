package com.lumina.design

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

var Bg by mutableStateOf(Color(0xFF11150C))
var Card by mutableStateOf(Color(0xFF1C2213))
var Lime by mutableStateOf(Color(0xFFC6F432))
val Glass = Color(0xD11A1A1F)
var Muted by mutableStateOf(Color(0xFFAEB89A))
val Poppins = FontFamily(Font(R.font.poppins_regular), Font(R.font.poppins_semibold, FontWeight.SemiBold), Font(R.font.poppins_bold, FontWeight.Bold))

private fun TextStyle.poppins() = copy(fontFamily = Poppins)

/** Buttons, dialogs, menus and text fields take their font from here. */
private fun poppinsType() = Typography().run {
    Typography(
        displayLarge.poppins(), displayMedium.poppins(), displaySmall.poppins(),
        headlineLarge.poppins(), headlineMedium.poppins(), headlineSmall.poppins(),
        titleLarge.poppins(), titleMedium.poppins(), titleSmall.poppins(),
        bodyLarge.poppins(), bodyMedium.poppins(), bodySmall.poppins(),
        labelLarge.poppins(), labelMedium.poppins(), labelSmall.poppins(),
    )
}

private fun Intent.videoUri(): Uri? = when (action) {
    Intent.ACTION_VIEW -> data
    Intent.ACTION_SEND -> @Suppress("DEPRECATION") (getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
    else -> null
}

private fun MainActivity.persistVideoReadPermission(intent: Intent, uri: Uri) {
    val hasPersistableGrant = intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
    val hasReadGrant = intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
    if (!hasPersistableGrant || !hasReadGrant) return

    try {
        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (error: SecurityException) {
        android.util.Log.w("Lumina", "The video provider did not allow persistent access.", error)
    }
}

class MainActivity : ComponentActivity() {
    private var video by mutableStateOf<Uri?>(null)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 701)
        }
        if (!settings().getBoolean("lime_default", false)) settings().edit().putString("Accent color", "Lime").putBoolean("lime_default", true).apply()
        applyAccent(settings().getString("Accent color", "Lime") ?: "Lime")
        // The old separate switch is now the System theme choice.
        if (settings().getBoolean("follow_system", false)) settings().edit().putString("Theme mode", "System").remove("follow_system").apply()
        applyPlanTheme(this)
        // If Android closed the app in the background, reopen the same video; the player resumes it.
        video = if (b == null) {
            intent.videoUri()?.also { persistVideoReadPermission(intent, it) }
        } else {
            b.getString("video")?.let(Uri::parse)
        }
        setContent {
            val light = Bg == LightBg
            val text = if (light) Color(0xFF171C0E) else Color(0xFFF3F7E8)
            val colors = if (light) lightColorScheme(primary = Lime, onPrimary = Ink, secondaryContainer = Card, surface = Card, onSurface = text)
                else darkColorScheme(primary = Lime, onPrimary = Ink, secondaryContainer = Card, surface = Card, onSurface = text)
            MaterialTheme(colorScheme = colors, typography = poppinsType()) {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = Poppins, color = text), LocalContentColor provides text) {
                    val current = video
                    if (current != null) key(current) {
                        PlayerExtras(current, { video = it }) {
                            Box(Modifier.fillMaxSize()) {
                                Player(current) { video = null }
                                // No pointer input, so touches still reach the player.
                                if (settings().getString("Night filter", "Off") == "On") Box(Modifier.fillMaxSize().background(Color(0x26FF8A00)))
                            }
                        }
                    }
                    else Home { video = it }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        video?.let { outState.putString("video", it.toString()) }
    }

    override fun onDestroy() {
        if (isFinishing && settings().getString("Clear history on exit", "Off") == "On") history().edit().clear().apply()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.videoUri()?.let {
            persistVideoReadPermission(intent, it)
            video = it
        }
    }
}

@Composable fun Home(play: (Uri) -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf("Home") }
    var mode by remember { mutableStateOf(if (ctx.opt("Remember library tab") == "On") ctx.settings().getString("library_tab", ctx.opt("Default library view")) ?: ctx.opt("Default library view") else ctx.opt("Default library view")) }
    var folder by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var gridMode by remember { mutableStateOf(ctx.settings().getBoolean("grid_mode", false)) }
    var refresh by remember { mutableIntStateOf(0) }
    // The player saves as it closes, after this screen is first drawn: draw Home once more.
    var saved by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { saved++ }
    var videos by remember { mutableStateOf(emptyList<Video>()) }
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Keeps the thumbnail and Resume working after the app restarts.
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            play(uri)
        }
    }
    LaunchedEffect(Unit) { ask.launch(permission) }
    LaunchedEffect(refresh) { videos = withContext(Dispatchers.IO) { loadVideos(ctx) } }
    val hiddenUris = ctx.settings().getStringSet("hidden_videos", emptySet()).orEmpty()
    val recent = remember(videos, refresh, tab, hiddenUris, saved) {
        ctx.history().getString("recent", "").orEmpty().split("\n")
            .mapNotNull { u -> videos.find { it.uri.toString() == u } }
            .filterNot { ctx.opt("Show hidden videos") != "On" && it.uri.toString() in hiddenUris }
    }
    val libraryVideos = remember(videos, hiddenUris, tab) {
        videos.filterNot { (!ctx.opt("Show hidden folders").equals("On") && (it.folder.startsWith(".") || it.name.startsWith("."))) ||
            (!ctx.opt("Show hidden videos").equals("On") && it.uri.toString() in hiddenUris) }
    }
    val sorted = remember(libraryVideos, tab) {
        val result = when (ctx.opt("Sort by")) {
            "Name" -> libraryVideos.sortedBy { it.name.lowercase() }
            "Duration" -> libraryVideos.sortedByDescending { it.duration }
            "Folder" -> libraryVideos.sortedBy { it.folder.lowercase() }
            else -> libraryVideos.sortedByDescending { it.added }
        }
        if (ctx.opt("Sort order") == "Ascending") result.reversed() else result
    }
    BackHandler(folder != null) { folder = null }

    Box(Modifier.fillMaxSize().background(Bg).safeDrawingPadding()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 16 }) togetherWith (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -it / 16 }) },
            label = "home-tab-transition"
        ) { activeTab ->
            key(activeTab) {
            LazyColumn(Modifier.fillMaxSize().animateContentSize(tween(220)), contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item { Text(if (activeTab == "Home") "Lumina" else activeTab, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
                when (activeTab) {
                    "Home" -> item { key(saved) { LuminaHome(libraryVideos, play) { pick.launch(arrayOf("video/*")) } } }
                    "Library" -> {
                        item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Folders", "Videos", "Recent").forEach { m -> Chip(m, mode == m) { mode = m; if (ctx.opt("Remember library tab") == "On") ctx.settings().edit().putString("library_tab", m).apply(); folder = null } }; Chip(if (gridMode) "Grid" else "List", gridMode) { gridMode = !gridMode; ctx.settings().edit().putBoolean("grid_mode", gridMode).apply() }; Chip("Refresh") { ask.launch(permission); refresh++ } } }
                        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape, placeholder = { Text("Search videos") }, leadingIcon = { Icon(Icons.Outlined.Search, null) }) }
                        val inside = folder
                        if (videos.isEmpty()) item { Text("No videos found. Allow video access, then tap Refresh.", color = Muted, fontSize = 13.sp) }
                        if (mode == "Folders" && inside == null && query.isBlank()) {
                            items(libraryVideos.groupBy { it.folder }.toList()) { (name, list) -> Line(Icons.Outlined.Folder, name, "${list.size} videos") { folder = name } }
                        } else {
                            val source = if (mode == "Recent") recent else sorted
                            val filtered = source.filter { (inside == null || it.folder == inside) && it.name.contains(query, true) }
                            if (gridMode) {
                                items(filtered.chunked(2)) { pair ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        pair.forEach { VideoGridCard(it, play) { refresh++ } }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(filtered) { VideoRow(it, play) { refresh++ } }
                            }
                        }
                    }
                    else -> item { ModernSettings { ctx.history().edit().clear().apply(); refresh++ } }
                }
            }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).animateContentSize(tween(180)).padding(bottom = 16.dp).background(Color(0xF216161B), CircleShape).border(1.dp, Color(0x14FFFFFF), CircleShape).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Home" to Icons.Outlined.Home, "Library" to Icons.Outlined.Folder, "Settings" to Icons.Outlined.Tune).forEach { (n, i) ->
                val on = tab == n
                Row(Modifier.clip(CircleShape).background(if (on) Lime else Color.Transparent).clickable { tab = n; folder = null }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(i, n, tint = if (on) Ink else Color(0xB3FFFFFF))
                    if (on) Text("  $n", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable fun Chip(t: String, on: Boolean = false, click: () -> Unit) {
    Box(Modifier.clip(CircleShape).background(if (on) Lime else Card).clickable(onClick = click).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(t, color = if (on) Ink else LocalContentColor.current, fontSize = 12.sp)
    }
}

@Composable fun Line(icon: androidx.compose.ui.graphics.vector.ImageVector, t: String, s: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(56.dp).background(Card, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Lime) }
        Column { Text(t, fontSize = 14.sp); Text(s, fontSize = 12.sp, color = Muted) }
    }
}
