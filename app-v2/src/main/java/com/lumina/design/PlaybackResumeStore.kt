package com.lumina.design

import android.content.Context
import android.util.Base64

/**
 * One durable checkpoint per video URI.
 * Uses the app's existing history preferences so checkpoints survive process death.
 */
class PlaybackResumeStore(context: Context) {
    private val preferences = context.applicationContext.history()

    fun load(videoId: String): Long {
        if (videoId.isBlank()) return 0L
        return preferences.getLong(key(videoId), 0L).coerceAtLeast(0L)
    }

    @Synchronized
    fun save(videoId: String, positionMs: Long, durationMs: Long, thresholdMs: Long = 0L, synchronous: Boolean = false): Long {
        if (videoId.isBlank()) return 0L
        // A transient zero during prepare/buffering must not erase a valid checkpoint.
        if (positionMs <= 0L) return load(videoId)

        val normalized = if (durationMs > 0L && durationMs != androidx.media3.common.C.TIME_UNSET) {
            val clamped = positionMs.coerceAtMost(durationMs)
            if (durationMs - clamped <= thresholdMs.coerceAtLeast(0L)) 0L else clamped
        } else positionMs

        if (normalized <= 0L) {
            clear(videoId, synchronous)
            return 0L
        }

        val editor = preferences.edit().putLong(key(videoId), normalized)
        if (synchronous) editor.commit() else editor.apply()
        return normalized
    }

    @Synchronized
    fun clear(videoId: String, synchronous: Boolean = false) {
        if (videoId.isBlank()) return
        val editor = preferences.edit().remove(key(videoId))
        if (synchronous) editor.commit() else editor.apply()
    }

    private fun key(videoId: String): String {
        val encoded = Base64.encodeToString(
            videoId.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE
        )
        return "resume_position:$encoded"
    }
}
