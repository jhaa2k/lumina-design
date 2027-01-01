package com.lumina.design

import android.content.Context
import android.util.Base64
import java.util.concurrent.ConcurrentHashMap

/**
 * Durable, per-video playback checkpoints.
 *
 * The player owns playback policy and lifecycle timing. This class only stores
 * and resolves positions, so it can be unit-tested independently of ExoPlayer.
 */
class PositionStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "lumina_v2_positions",
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun load(videoId: String): Long {
        if (videoId.isBlank()) return 0L
        memory[videoId]?.let { return it }

        val stored = runCatching {
            preferences.getString(storageKey(videoId), null)?.toLongOrNull()
        }.getOrNull()

        if (stored == null || stored <= 0L) {
            if (runCatching { preferences.contains(storageKey(videoId)) }.getOrDefault(false)) {
                clear(videoId)
            }
            return 0L
        }

        memory[videoId] = stored
        return stored
    }

    @Synchronized
    fun save(
        videoId: String,
        positionMs: Long,
        durationMs: Long,
        seekable: Boolean,
        synchronous: Boolean = false
    ): Long {
        if (videoId.isBlank() || !seekable || positionMs <= 0L) {
            if (videoId.isNotBlank() && positionMs <= 0L) clear(videoId, synchronous)
            return 0L
        }

        val normalized = normalize(positionMs, durationMs)
        if (normalized == 0L) {
            clear(videoId, synchronous)
            return 0L
        }

        memory[videoId] = normalized
        val edit = preferences.edit().putString(storageKey(videoId), normalized.toString())
        if (synchronous) {
            if (!edit.commit()) android.util.Log.e("LuminaV2", "Checkpoint commit failed.")
        } else {
            edit.apply()
        }
        return normalized
    }

    @Synchronized
    fun resolve(videoId: String, savedPositionMs: Long, durationMs: Long, seekable: Boolean): Long {
        if (videoId.isBlank() || !seekable || savedPositionMs <= 0L) return 0L

        val resolved = normalize(savedPositionMs, durationMs)
        if (resolved == 0L) clear(videoId)
        else memory[videoId] = resolved
        return resolved
    }

    @Synchronized
    fun clear(videoId: String, synchronous: Boolean = false) {
        if (videoId.isBlank()) return
        memory.remove(videoId)
        val edit = preferences.edit().remove(storageKey(videoId))
        if (synchronous) {
            if (!edit.commit()) android.util.Log.e("LuminaV2", "Checkpoint clear failed.")
        } else {
            edit.apply()
        }
    }

    private fun storageKey(videoId: String): String {
        val encoded = Base64.encodeToString(
            videoId.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE
        )
        return "position:$encoded"
    }

    companion object {
        private val memory = ConcurrentHashMap<String, Long>()

        /** Unknown duration keeps the checkpoint; known duration clamps and detects completion. */
        fun normalize(positionMs: Long, durationMs: Long): Long {
            if (positionMs <= 0L) return 0L
            if (durationMs <= 0L) return positionMs
            val clamped = positionMs.coerceAtMost(durationMs)
            return if (durationMs - clamped <= 5_000L) 0L else clamped
        }
    }
}
