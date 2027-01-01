package com.lumina.design

import android.content.Context
import android.util.Base64
import java.util.concurrent.ConcurrentHashMap

/** Per-video checkpoint storage. Player lifecycle and playback policy stay outside this class. */
class PositionStore(context: Context) {
    private val prefs = context.getSharedPreferences("lumina_playback_positions", Context.MODE_PRIVATE)

    fun load(videoId: String): Long {
        if (videoId.isBlank()) return 0L
        memory[videoId]?.let { return it }
        return runCatching {
            val raw = prefs.getString(key(videoId), null) ?: return 0L
            raw.toLongOrNull()?.takeIf { it >= 0L }?.also { memory[videoId] = it } ?: run {
                clear(videoId)
                0L
            }
        }.getOrDefault(0L)
    }

    fun save(videoId: String, positionMs: Long, durationMs: Long, seekable: Boolean, synchronous: Boolean = false): Long {
        if (!seekable || videoId.isBlank()) return 0L
        val normalized = normalize(positionMs, durationMs)
        if (normalized == 0L) {
            clear(videoId, synchronous)
            return 0L
        }
        memory[videoId] = normalized
        val editor = prefs.edit().putString(key(videoId), normalized.toString())
        if (synchronous) editor.commit() else editor.apply()
        return normalized
    }

    fun resolve(videoId: String, savedPositionMs: Long, durationMs: Long, seekable: Boolean): Long {
        if (!seekable || savedPositionMs < 0L) return 0L
        val resolved = normalize(savedPositionMs, durationMs)
        if (resolved == 0L && savedPositionMs > 0L) clear(videoId)
        else if (resolved > 0L) memory[videoId] = resolved
        return resolved
    }

    fun clear(videoId: String, synchronous: Boolean = false) {
        if (videoId.isBlank()) return
        memory.remove(videoId)
        val editor = prefs.edit().remove(key(videoId))
        if (synchronous) editor.commit() else editor.apply()
    }

    private fun key(videoId: String): String =
        "video_" + Base64.encodeToString(videoId.toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)

    companion object {
        private val memory = ConcurrentHashMap<String, Long>()

        /** Corrupt values become zero; duration changes are clamped before finished detection. */
        fun normalize(positionMs: Long, durationMs: Long): Long {
            if (positionMs <= 0L) return 0L
            if (durationMs <= 0L) return positionMs
            val clamped = positionMs.coerceAtMost(durationMs)
            return if (durationMs - clamped <= 5_000L) 0L else clamped
        }
    }
}
