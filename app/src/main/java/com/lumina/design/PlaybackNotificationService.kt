package com.lumina.design

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.exoplayer.ExoPlayer

class PlaybackNotificationService : Service() {
    companion object {
        const val CHANNEL = "lumina_playback"
        const val ID = 4201
        const val EXTRA_TITLE = "title"
        @Volatile var activePlayer: ExoPlayer? = null
        @Volatile var activeTitle: String = "Lumina"

        fun attach(context: Context, player: ExoPlayer, title: String) {
            activePlayer = player
            activeTitle = title
            val intent = Intent(context, PlaybackNotificationService::class.java).putExtra(EXTRA_TITLE, title)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun refresh(context: Context, player: ExoPlayer, title: String) {
            activePlayer = player
            activeTitle = title
            val intent = Intent(context, PlaybackNotificationService::class.java).putExtra(EXTRA_TITLE, title)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun detach(context: Context, player: ExoPlayer) {
            if (activePlayer === player) activePlayer = null
            runCatching { context.stopService(Intent(context, PlaybackNotificationService::class.java)) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Playback controls", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Controls for the video currently playing"
                    setShowBadge(false)
                }
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: activeTitle
        activeTitle = title
        if (activePlayer == null || applicationContext.settings().getString("Playback notification", "On") == "Off") {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(ID, buildNotification())
        return START_NOT_STICKY
    }

    private fun actionIntent(action: String, request: Int): PendingIntent {
        val intent = Intent(this, PlaybackActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(this, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun buildNotification(): Notification {
        val player = activePlayer
        val playing = player?.isPlaying == true
        val compact = applicationContext.settings().getString("Notification buttons", "Play/Pause + Seek") != "Play/Pause only"
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (applicationContext.settings().getString("Show video title", "On") == "On") activeTitle else "Lumina")
            .setContentText(if (playing) "Now playing" else "Playback paused")
            .setContentIntent(PendingIntent.getActivity(this, 10, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(0xFFC6F432.toInt())
        if (compact) builder.addAction(
            R.drawable.ic_notification_rewind,
            "Rewind 10 seconds",
            actionIntent(PlaybackActionReceiver.REWIND, 1)
        )
        builder.addAction(
            if (playing) R.drawable.ic_notification_pause else R.drawable.ic_notification_play,
            if (playing) "Pause" else "Play",
            actionIntent(PlaybackActionReceiver.TOGGLE, 2)
        )
        if (compact) builder.addAction(
            R.drawable.ic_notification_forward,
            "Forward 10 seconds",
            actionIntent(PlaybackActionReceiver.FORWARD, 3)
        )
        builder.setStyle(
            NotificationCompat.MediaStyle().setShowActionsInCompactView(
                if (compact) intArrayOf(0, 1, 2) else intArrayOf(0)
            )
        )
        return builder.build()
    }

    fun update() {
        if (activePlayer == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else {
            getSystemService(NotificationManager::class.java).notify(ID, buildNotification())
        }
    }

    override fun onDestroy() { stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy() }

    override fun onBind(intent: Intent?): IBinder? = null
}

class PlaybackActionReceiver : BroadcastReceiver() {
    companion object {
        const val TOGGLE = "com.lumina.design.PLAY_PAUSE"
        const val REWIND = "com.lumina.design.REWIND"
        const val FORWARD = "com.lumina.design.FORWARD"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val player = PlaybackNotificationService.activePlayer ?: return
        when (intent.action) {
            TOGGLE -> if (player.isPlaying) player.pause() else player.play()
            REWIND -> if (player.isCurrentMediaItemSeekable) player.seekTo((player.currentPosition - 10000L).coerceAtLeast(0L))
            FORWARD -> if (player.isCurrentMediaItemSeekable) player.seekTo((player.currentPosition + 10000L).coerceAtMost(player.duration.coerceAtLeast(0L)))
        }
        PlaybackNotificationService.refresh(context, player, PlaybackNotificationService.activeTitle)
    }
}
