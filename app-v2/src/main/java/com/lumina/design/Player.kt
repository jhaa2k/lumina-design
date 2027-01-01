package com.lumina.design

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.TypedValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import kotlinx.coroutines.delay

private val Dark = Color(0xAD19191C)
fun time(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

private fun fileName(ctx: Context, uri: Uri): String = runCatching {
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
}.getOrNull() ?: uri.lastPathSegment ?: "Video"

private fun savePlaybackCheckpoint(ctx: Context, uri: Uri, title: String, positionMs: Long, durationMs: Long, seekable: Boolean, synchronous: Boolean = false) {
    if (ctx.opt("Private mode") == "On" || !seekable) return
    val store = PositionStore(ctx)
    val saved = store.save(uri.toString(), positionMs, durationMs, seekable, synchronous)
    val duration = durationMs.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
    val recentLimit = ctx.opt("Maximum recent videos").toIntOrNull()?.coerceAtLeast(1) ?: 20
    val prefs = ctx.history()
    val recent = (listOf(uri.toString()) + prefs.getString("recent", "").orEmpty().split("\n")).filter { it.isNotBlank() }.distinct().take(recentLimit)
    val editor = prefs.edit().putString("last_uri", uri.toString()).putString("last_thumbnail_uri", uri.toString()).putString("last_title", title).putLong("last_duration", duration).putLong("last_position", saved).putLong(uri.toString(), saved).putString("recent", recent.joinToString("\n"))
    if (synchronous) { if (!editor.commit()) android.util.Log.e("Lumina", "Could not persist playback history.") } else editor.apply()
}
private fun orientation(name: String) = when (name) {
    "Portrait" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    "Landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    "Follow system" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    else -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
}

@Composable fun Player(uri: Uri, close: () -> Unit) {
    val ctx = LocalContext.current
    val activity = ctx as ComponentActivity
    val prefs = remember { ctx.history() }
    val audio = remember { ctx.getSystemService(AudioManager::class.java) }
    val title = remember { fileName(ctx, uri) }
    val step = remember { ctx.opt("Seek step (seconds)").toLongOrNull()?.times(1000) ?: 10000L }
    val doubleTapStep = remember { ctx.opt("Double-tap interval").toLongOrNull()?.times(1000) ?: step }
    val hideAfter = remember { ctx.opt("Auto-hide delay (seconds)").toLong() * 1000 }
    val boost = remember { ctx.opt("Long-press speed").toFloatOrNull() }
    val swipeSeek = remember { ctx.opt("Swipe to seek") == "On" }
    val swipeLight = remember { ctx.opt("Brightness swipe") == "On" }
    val swipeVolume = remember { ctx.opt("Volume swipe") == "On" }
    val doubleTap = remember { ctx.opt("Double-tap seek") == "On" }
    val showLock = remember { ctx.opt("Show lock button") == "On" }
    val showPip = remember { ctx.opt("Show picture-in-picture") == "On" }
    val showSleep = remember { ctx.opt("Show sleep timer") == "On" }
    val showSubs = remember { ctx.opt("Show subtitle control") == "On" }
    val showAudio = remember { ctx.opt("Show audio control") == "On" }
    val showAspect = remember { ctx.opt("Show aspect ratio control") == "On" }
    val showSpeed = remember { ctx.opt("Show playback speed control") == "On" }
    val showSeekButtons = remember { ctx.opt("Show rewind and forward") == "On" }
    val playerVolume = remember { (ctx.opt("Player volume").removeSuffix("%").toFloatOrNull() ?: 100f) / 100f }
    val notifyPlayback = remember { ctx.opt("Playback notification") != "Off" }
    val startPlaybackAutomatically = remember { ctx.opt("Start playback automatically") != "Off" }
    // Capture the saved checkpoint before creating ExoPlayer. Passing it to setMediaItem
    // is more reliable than seeking before prepare(), especially for content:// videos.
    val positionStore = remember { PositionStore(ctx) }
    val resumePosition = remember(uri) {
        if (ctx.opt("Resume playback") == "On" && ctx.opt("Private mode") != "On") positionStore.load(uri.toString()) else 0L
    }
    val defaultSpeed = remember {
        ctx.opt("Default speed").toFloatOrNull()?.takeIf { it.isFinite() && it in 0.25f..2f } ?: 1f
    }
    var speed by remember {
        val rememberedSpeed = prefs.getString("last_speed", null)?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it in 0.25f..2f }
        mutableFloatStateOf(
            if (ctx.opt("Remember playback speed") == "On") rememberedSpeed ?: defaultSpeed else defaultSpeed
        )
    }
    var loop by remember { mutableStateOf(ctx.opt("Loop by default") == "On") }
    val exo = remember {
        ExoPlayer.Builder(ctx).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, ctx.opt("Audio focus") != "Keep playing")
            volume = playerVolume
            setHandleAudioBecomingNoisy(true)
            val audioLang = when (ctx.opt("Preferred audio language")) { "English" -> "en"; "Hindi" -> "hi"; "Odia" -> "or"; else -> null }
            val subtitleLang = when (ctx.opt("Preferred subtitle language")) { "English" -> "en"; "Hindi" -> "hi"; "Odia" -> "or"; else -> null }
            val trackParams = trackSelectionParameters.buildUpon()
            if (audioLang != null) trackParams.setPreferredAudioLanguage(audioLang)
            if (subtitleLang != null) trackParams.setPreferredTextLanguage(subtitleLang)
            if (ctx.opt("Preferred subtitle language") == "None") trackParams.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            setTrackSelectionParameters(trackParams.build())
            setMediaItem(MediaItem.fromUri(uri), resumePosition)
            setPlaybackSpeed(speed)
            repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            prepare()
            if (startPlaybackAutomatically && resumePosition <= 0L) play()
        }
    }
    var audioEffects by remember { mutableStateOf<AudioEffectsController?>(null) }
    var playbackStarted by remember(uri) {
        mutableStateOf(exo.playbackState == Player.STATE_READY || exo.playbackState == Player.STATE_ENDED)
    }
    var resumePositionApplied by remember(uri) { mutableStateOf(resumePosition <= 0L) }
    var resumeSeekRequested by remember(uri) { mutableStateOf(false) }
    var pos by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(C.TIME_UNSET) }
    var playing by remember { mutableStateOf(true) }
    var controls by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var resize by remember { mutableIntStateOf(listOf("Fit", "Crop", "Stretch").indexOf(ctx.opt("Aspect ratio")).coerceAtLeast(0)) }
    var sleep by remember { mutableIntStateOf(0) }
    var landscape by remember { mutableStateOf(ctx.opt("Orientation") != "Portrait") }
    var tracks by remember { mutableStateOf<Int?>(null) }
    var hud by remember { mutableStateOf<String?>(null) }
    var restartMenu by remember { mutableStateOf(false) }
    val modes = listOf(AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit", AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Crop", AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch")

    val subtitle = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { sub ->
        if (sub != null) {
            val name = fileName(ctx, sub).lowercase()
            val mime = if (name.endsWith(".vtt")) MimeTypes.TEXT_VTT else if (name.endsWith(".ass") || name.endsWith(".ssa")) MimeTypes.TEXT_SSA else MimeTypes.APPLICATION_SUBRIP
            val config = MediaItem.SubtitleConfiguration.Builder(sub).setMimeType(mime).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
            val at = exo.currentPosition
            exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).build()
            exo.setMediaItem(MediaItem.Builder().setUri(uri).setSubtitleConfigurations(listOf(config)).build(), at)
            exo.prepare()
            exo.play()
        }
    }

    DisposableEffect(Unit) {
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        activity.requestedOrientation = orientation(ctx.opt("Orientation"))
        fun save(synchronous: Boolean = false) {
            if (!playbackStarted || exo.currentMediaItem == null || !resumePositionApplied || !exo.isCurrentMediaItemSeekable) return
            savePlaybackCheckpoint(ctx, uri, title, exo.currentPosition, exo.duration, true, synchronous)
        }
        if (notifyPlayback) PlaybackNotificationService.attach(ctx, exo, title)
        val mediaListener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) save()
                if (notifyPlayback) PlaybackNotificationService.refresh(ctx, exo, title)
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    positionStore.clear(uri.toString(), synchronous = true)
                    ctx.history().edit().putLong(uri.toString(), 0L).putLong("last_position", 0L).apply()
                }
                if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) playbackStarted = true
                if (playbackState == Player.STATE_READY && resumePositionApplied && resumePosition > 0L) {
                    android.util.Log.i("Lumina", "Resume checkpoint restored at " + exo.currentPosition + " ms for " + uri)
                }
                if (notifyPlayback) PlaybackNotificationService.refresh(ctx, exo, title)
            }
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                save()
            }
            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.e("Lumina", "Could not play video: $uri", error)
                hud = "This video could not be opened"
            }
        }
        exo.addListener(mediaListener)
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE || e == Lifecycle.Event.ON_STOP) save(synchronous = true)
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            save(synchronous = true)
            activity.lifecycle.removeObserver(observer)
            exo.removeListener(mediaListener)
            PlaybackNotificationService.detach(ctx, exo)
            if (ctx.opt("Remember playback speed") == "On") prefs.edit().putString("last_speed", speed.toString()).apply()
            audioEffects?.release()
            audioEffects = null
            exo.release()
            bars.show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity.window.attributes = activity.window.attributes.apply { screenBrightness = -1f }
        }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 702)
        }
        var checkpoint = 0
        var resumeWaitMs = 0
        while (true) {
            if (!resumePositionApplied && exo.playbackState == Player.STATE_READY) {
                if (exo.isCurrentMediaItemSeekable) {
                    val actualDuration = exo.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: C.TIME_UNSET
                    val target = positionStore.resolve(uri.toString(), resumePosition, actualDuration, true)
                    if (resumePosition > 0L && target == 0L) {
                        positionStore.clear(uri.toString())
                        ctx.history().edit().putLong(uri.toString(), 0L).putLong("last_position", 0L).apply()
                    }
                    val distance = kotlin.math.abs(exo.currentPosition - target)
                    if (!resumeSeekRequested) {
                        if (distance <= 1000L) {
                            resumePositionApplied = true
                            if (target > 0L) hud = "Resume from " + time(target)
                            android.util.Log.i("Lumina", "Resume position already active at " + exo.currentPosition + " ms for " + uri)
                            if (startPlaybackAutomatically) exo.play()
                        } else {
                            // Do not allow pause/stop callbacks to save the initial zero position
                            // while ExoPlayer is still processing this asynchronous seek.
                            resumeSeekRequested = true
                            exo.seekTo(target)
                        }
                    } else if (distance <= 1500L) {
                        resumePositionApplied = true
                        hud = "Resume from " + time(target)
                        android.util.Log.i("Lumina", "Resume seek completed at " + exo.currentPosition + " ms for " + uri)
                        if (startPlaybackAutomatically) exo.play()
                    }
                } else if (resumeWaitMs >= 12000) {
                    android.util.Log.w("Lumina", "Resume not supported by this video source: " + uri)
                    hud = "This video does not support resume seeking"
                    resumePositionApplied = true
                    if (startPlaybackAutomatically) exo.play()
                }
            }
            if (audioEffects == null && exo.audioSessionId > 0) audioEffects = runCatching { AudioEffectsController(ctx, exo.audioSessionId).also { it.apply() } }.getOrNull()
            pos = exo.currentPosition
            durationMs = exo.duration
            playing = exo.playWhenReady
            if (++checkpoint % 20 == 0 && playbackStarted &&
                exo.playbackState == Player.STATE_READY && exo.isCurrentMediaItemSeekable && resumePositionApplied
            ) {
                savePlaybackCheckpoint(ctx, uri, title, exo.currentPosition, exo.duration, true)
            }
            delay(250)
            if (!resumePositionApplied) resumeWaitMs += 250
        }
    }
    LaunchedEffect(hud) { if (hud != null) { delay(900); hud = null } }
    LaunchedEffect(controls, playing, tracks) { if (controls && playing && tracks == null) { delay(hideAfter); controls = false } }
    LaunchedEffect(sleep) { if (sleep > 0) { delay(sleep * 60000L); exo.pause(); sleep = 0 } }
    BackHandler { if (!locked) close() }

    fun jump(ms: Long) {
        if (!exo.isCurrentMediaItemSeekable) {
            hud = "Seeking is unavailable for this video"
            return
        }
        val duration = exo.duration
        val target = (exo.currentPosition + ms).coerceAtLeast(0L).let { if (duration > 0) it.coerceAtMost(duration) else it }
        exo.seekTo(target)
        hud = if (ms > 0) "+${ms / 1000} seconds" else "${ms / 1000} seconds"
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView({ PlayerView(it).apply {
            useController = false
            player = exo
            keepScreenOn = ctx.opt("Keep screen on") == "On"
            subtitleView?.setApplyEmbeddedStyles(false)
            val subtitleSize = when (ctx.opt("Subtitle size")) { "Small" -> 14f; "Large" -> 22f; "Extra large" -> 28f; else -> 18f }
            subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSize)
            val foreground = when (ctx.opt("Subtitle text color")) { "Yellow" -> android.graphics.Color.YELLOW; "Lime" -> android.graphics.Color.rgb(198,244,50); "Cyan" -> android.graphics.Color.CYAN; else -> android.graphics.Color.WHITE }
            val background = when (ctx.opt("Subtitle background")) { "Black" -> android.graphics.Color.BLACK; "Dark" -> android.graphics.Color.DKGRAY; else -> android.graphics.Color.TRANSPARENT }
            val bottom = when (ctx.opt("Subtitle vertical position")) { "Low" -> 0.02f; "High" -> 0.14f; else -> 0.08f }
            subtitleView?.setBottomPaddingFraction(bottom)
            val edge = if (ctx.opt("Subtitle edge") == "Outline") CaptionStyleCompat.EDGE_TYPE_OUTLINE else if (ctx.opt("Subtitle edge") == "Drop shadow") CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW else CaptionStyleCompat.EDGE_TYPE_NONE
            subtitleView?.setStyle(CaptionStyleCompat(foreground, background, android.graphics.Color.TRANSPARENT, edge, android.graphics.Color.BLACK, null))
        } }, Modifier.fillMaxSize(), update = { it.resizeMode = modes[resize].first })
        Box(Modifier.fillMaxSize()
            .pointerInput(locked) {
                detectTapGestures(
                    onTap = { controls = !controls },
                    onDoubleTap = { if (!locked && doubleTap) jump(if (it.x < size.width / 2) -doubleTapStep else doubleTapStep) },
                    onLongPress = { if (!locked && boost != null) { exo.setPlaybackSpeed(boost); hud = "${boost}x speed" } },
                    onPress = { tryAwaitRelease(); exo.setPlaybackSpeed(speed) },
                )
            }
            .pointerInput(locked) {
                if (locked) return@pointerInput
                var left = false
                var brightnessGesture = true
                var volumeGesture = false
                var level = 0f
                val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val brightnessLeft = ctx.opt("Brightness gesture side") == "Left"
                val volumeLeft = ctx.opt("Volume gesture side") == "Left"
                detectVerticalDragGestures(onDragStart = {
                    left = it.x < size.width / 2
                    brightnessGesture = left == brightnessLeft
                    volumeGesture = left == volumeLeft && !brightnessGesture
                    level = if (brightnessGesture) activity.window.attributes.screenBrightness.takeIf { b -> b >= 0 } ?: .5f
                    else audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
                }) { _, dy ->
                    if ((brightnessGesture && swipeLight) || (volumeGesture && swipeVolume)) {
                        controls = false
                        level = (level - dy / size.height).coerceIn(0f, 1f)
                        if (brightnessGesture) activity.window.attributes = activity.window.attributes.apply { screenBrightness = level }
                        else if (volumeGesture) audio.setStreamVolume(AudioManager.STREAM_MUSIC, (level * max).toInt(), 0)
                        hud = "${if (brightnessGesture) "Brightness" else "Volume"} ${(level * 100).toInt()}%"
                    }
                }
            }
            .pointerInput(locked) {
                if (locked || !swipeSeek) return@pointerInput
                var target = 0L
                detectHorizontalDragGestures(
                    onDragStart = { target = exo.currentPosition },
                    onDragEnd = {
                        if (exo.isCurrentMediaItemSeekable) exo.seekTo(target)
                        else hud = "Seeking is unavailable for this video"
                    }
                ) { _, dx ->
                    if (exo.isCurrentMediaItemSeekable) {
                        target = (target + (dx / size.width * 90000).toLong()).coerceIn(0L, exo.duration.coerceAtLeast(0L))
                        hud = "Seek ${time(target)}"
                    }
                }
            })

        Box(Modifier.fillMaxSize().displayCutoutPadding()) {
            AnimatedVisibility(
                visible = controls && locked,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { -it / 3 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 3 }
            ) {
                Round(Icons.Outlined.Lock, "Unlock") { locked = false }
            }
            AnimatedVisibility(
                visible = controls && !locked,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 18 },
                exit = fadeOut(tween(130)) + slideOutVertically(tween(160)) { it / 18 }
            ) {
                Box(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Round(Icons.Outlined.ArrowBack, "Back", click = close)
                        Text(title, Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Round(Icons.Outlined.Share, "Share video") {
                            val share = Intent(Intent.ACTION_SEND).apply { type = "video/*"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                            ctx.startActivity(Intent.createChooser(share, "Share video"))
                        }
                        Box {
                            Round(Icons.Outlined.MoreVert, "More options") { restartMenu = true }
                            DropdownMenu(expanded = restartMenu, onDismissRequest = { restartMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Restart from beginning") },
                                    onClick = {
                                        restartMenu = false
                                        positionStore.clear(uri.toString(), synchronous = true)
                                        ctx.history().edit().putLong(uri.toString(), 0L).putLong("last_position", 0L).apply()
                                        resumePositionApplied = true
                                        resumeSeekRequested = false
                                        exo.seekTo(0L)
                                        exo.play()
                                        hud = "Restarted from beginning"
                                    }
                                )
                            }
                        }
                        Round(Icons.Outlined.ScreenRotation, "Rotate") {
                            landscape = !landscape
                            activity.requestedOrientation = orientation(if (landscape) "Landscape" else "Portrait")
                        }
                        if (showPip) Round(Icons.Outlined.PictureInPicture, "Picture in picture") { controls = false; activity.enterPictureInPictureMode(PictureInPictureParams.Builder().build()) }
                        if (showLock) Round(Icons.Outlined.Lock, "Lock") { locked = true }
                    }
                    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (showSeekButtons) Round(Icons.Outlined.FastRewind, "Rewind") { jump(-step) }
                        IconButton({ if (playing) exo.pause() else exo.play(); playing = !playing }, Modifier.size(56.dp).background(Lime, CircleShape)) {
                            Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Play or pause", Modifier.size(34.dp), Bg)
                        }
                        if (showSeekButtons) Round(Icons.Outlined.FastForward, "Forward") { jump(step) }
                    }
                    Column(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val total = durationMs.takeIf { it > 0 && it != C.TIME_UNSET } ?: 1L
                        val canSeek = exo.isCurrentMediaItemSeekable && durationMs > 0 && durationMs != C.TIME_UNSET
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(time(pos), Modifier.width(48.dp), fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                            Canvas(
                                Modifier.weight(1f).height(24.dp)
                                    .pointerInput(total, canSeek) {
                                        detectTapGestures { point ->
                                            if (canSeek) {
                                                val target = (point.x / size.width * total).toLong().coerceIn(0L, total)
                                                exo.seekTo(target)
                                                pos = target
                                            }
                                        }
                                    }
                                    .pointerInput(total, canSeek) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            if (canSeek) {
                                                val target = (change.position.x / size.width * total).toLong().coerceIn(0L, total)
                                                exo.seekTo(target)
                                                pos = target
                                            }
                                        }
                                    }
                            ) {
                                val y = size.height / 2f
                                val end = size.width
                                val x = if (canSeek) (pos.toFloat() / total).coerceIn(0f, 1f) * end else 0f
                                drawLine(Color.White.copy(alpha = .28f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(end, y), strokeWidth = 2.dp.toPx())
                                if (canSeek && x > 0f) drawLine(Lime, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(x, y), strokeWidth = 2.dp.toPx())
                                if (canSeek) drawCircle(Lime, radius = 4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(x, y))
                            }
                            Text(if (durationMs > 0 && durationMs != C.TIME_UNSET) time(durationMs) else "--:--", Modifier.width(48.dp), fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
                        }
                        Row(Modifier.animateContentSize(tween(180)).background(Dark, CircleShape).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
                            if (showAspect) Dock(Icons.Outlined.AspectRatio, modes[resize].second) { resize = (resize + 1) % modes.size }
                            if (showSpeed) Dock(Icons.Outlined.Speed, "${speed}x") { speed = if (speed >= 2f) .25f else speed + .25f; exo.setPlaybackSpeed(speed) }
                            if (showSubs) Dock(Icons.Outlined.ClosedCaption, "Subs") { tracks = C.TRACK_TYPE_TEXT }
                            if (showAudio) Dock(Icons.Outlined.Speaker, "Audio") { tracks = C.TRACK_TYPE_AUDIO }
                            Dock(Icons.Outlined.Repeat, if (loop) "Loop on" else "Loop") { loop = !loop; exo.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF }
                            if (showSleep) Dock(Icons.Outlined.Timer, if (sleep == 0) "Sleep" else "${sleep} min") { sleep = when (sleep) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 } }
                        }
                    }
                }
            }
            val label = hud
            if (label != null) {
                Text(label, Modifier.align(Alignment.TopCenter).padding(top = 56.dp).background(Color(0xE0282828), CircleShape).padding(horizontal = 18.dp, vertical = 8.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    val type = tracks
    if (type != null) {
        val groups = exo.currentTracks.groups.filter { it.type == type }
        fun choose(group: Tracks.Group?) {
            val b = exo.trackSelectionParameters.buildUpon().setTrackTypeDisabled(type, group == null)
            if (group != null) b.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
            exo.trackSelectionParameters = b.build()
            tracks = null
        }
        AlertDialog(
            onDismissRequest = { tracks = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = Card,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 8.dp,
            confirmButton = { TextButton({ tracks = null }) { Text("Close") } },
            title = { Text(if (type == C.TRACK_TYPE_TEXT) "Subtitles" else "Audio track") },
            text = {
                Column {
                    if (groups.isEmpty()) Text("No tracks available in this video.", color = Muted, fontSize = 12.sp)
                    groups.forEachIndexed { i, g ->
                        val f = g.getTrackFormat(0)
                        TextButton({ choose(g) }) { Text((f.label ?: f.language ?: "Track ${i + 1}") + if (g.isSelected) "  ✓" else "", color = if (g.isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
                    }
                    if (type == C.TRACK_TYPE_TEXT) {
                        TextButton({ choose(null) }) { Text("Off") }
                        TextButton({ tracks = null; subtitle.launch(arrayOf("*/*")) }) { Text("Load subtitle file") }
                    }
                }
            },
        )
    }
}

@Composable private fun Round(i: ImageVector, label: String, m: Modifier = Modifier, click: () -> Unit) {
    IconButton(click, m.size(38.dp).background(Dark, CircleShape)) { Icon(i, label, Modifier.size(20.dp), Color.White) }
}

@Composable private fun Dock(i: ImageVector, t: String, click: () -> Unit) {
    Row(Modifier.clip(CircleShape).clickable(onClick = click).padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(i, null, Modifier.size(18.dp), Color.White)
        Text(" $t", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
